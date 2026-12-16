package com.freesize.app;

import android.content.Context;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Bounded in-memory input log. Off by default. One copy lives in each process
 * (app and Shizuku service); the app pulls the service's lines in small chunks.
 * Every diagnostic operation is guarded: logging can never throw into input handling.
 * Typed characters are never recorded (printing keys are logged without a key code).
 */
final class Diag {
    private static final String TAG = "FreeSize";
    static final int MAX_LINES = 3000;
    static final int CHUNK_CHARS = 100000; // keeps each Binder reply far below the 1 MB limit
    static volatile boolean enabled;

    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);
    private static boolean crashHandlerInstalled;

    static synchronized void add(String text) {
        if (enabled) addAlways(text);
    }

    /** For on-demand evidence capture, recorded even when continuous logging is off. */
    static synchronized void addAlways(String text) {
        try {
            if (text.length() > 400) text = text.substring(0, 400);
            LINES.addLast(TIME.format(new Date()) + " " + text);
            while (LINES.size() > MAX_LINES) LINES.removeFirst();
        } catch (Throwable t) {
            Log.w(TAG, "diag add failed", t);
        }
    }

    static synchronized int size() { return LINES.size(); }

    static synchronized void clear() { LINES.clear(); }

    /** Removes and returns up to maxChars of the oldest lines. */
    static synchronized String drain(int maxChars) {
        StringBuilder sb = new StringBuilder();
        while (!LINES.isEmpty()) {
            String next = LINES.peekFirst();
            if (sb.length() > 0 && sb.length() + next.length() + 1 > maxChars) break;
            sb.append(LINES.pollFirst()).append('\n');
        }
        return sb.toString();
    }

    /** Re-adds already-timestamped lines (from the service or a crash file). */
    static synchronized void addRaw(String block) {
        if (block == null || block.isEmpty()) return;
        for (String l : block.split("\n")) if (!l.isEmpty()) LINES.addLast(l);
        while (LINES.size() > MAX_LINES) LINES.removeFirst();
    }

    static synchronized String export(String header) {
        String[] all = LINES.toArray(new String[0]);
        java.util.Arrays.sort(all);
        StringBuilder sb = new StringBuilder(header).append('\n');
        for (String l : all) sb.append(l).append('\n');
        return sb.toString();
    }

    static void err(String where, Throwable t) {
        try {
            Log.w(TAG, where, t);
            add("ERR  " + where + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
        } catch (Throwable ignored) { }
    }

    /** Moves are sampled (1 in 10, chosen by event time so every stage logs the same ones). */
    static void motion(String stage, MotionEvent e, int display, String extra) {
        if (!enabled) return;
        try {
            int a = e.getActionMasked();
            if ((a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_HOVER_MOVE)
                    && e.getEventTime() % 10 != 0) return;
            add(String.format(Locale.US,
                    "MOT %s dev=%d(%s) src=0x%x act=%s actBtn=%d btns=0x%x tool=%d ptrs=%d "
                            + "x=%.1f y=%.1f vscroll=%.2f hscroll=%.2f meta=0x%x disp=%d down=%d t=%d %s",
                    stage, e.getDeviceId(), deviceName(e.getDeviceId()), e.getSource(),
                    MotionEvent.actionToString(e.getAction()), e.getActionButton(), e.getButtonState(),
                    e.getToolType(0), e.getPointerCount(), e.getX(), e.getY(),
                    e.getAxisValue(MotionEvent.AXIS_VSCROLL), e.getAxisValue(MotionEvent.AXIS_HSCROLL),
                    e.getMetaState(), display, e.getDownTime(), e.getEventTime(), extra));
        } catch (Throwable t) {
            err("diag motion", t);
        }
    }

    static void key(String stage, KeyEvent e, int display, String extra) {
        if (!enabled) return;
        try {
            String code = e.isPrintingKey() ? "CHAR(hidden)" : KeyEvent.keyCodeToString(e.getKeyCode());
            add(String.format(Locale.US,
                    "KEY %s dev=%d(%s) src=0x%x %s act=%s repeat=%d meta=0x%x flags=0x%x disp=%d %s",
                    stage, e.getDeviceId(), deviceName(e.getDeviceId()), e.getSource(), code,
                    e.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" : "UP", e.getRepeatCount(),
                    e.getMetaState(), e.getFlags(), display, extra));
        } catch (Throwable t) {
            err("diag key", t);
        }
    }

    private static String deviceName(int id) {
        try {
            InputDevice d = InputDevice.getDevice(id);
            return d == null ? "unavailable" : d.getName();
        } catch (Throwable t) {
            return "unavailable";
        }
    }

    /** On an uncaught exception, saves the log so the next start can recover it. */
    static void installCrashHandler(final Context context) {
        if (crashHandlerInstalled) return;
        crashHandlerInstalled = true;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    if (enabled) {
                        String trace = Log.getStackTraceString(error);
                        addAlways("CRASH thread=" + thread.getName() + " "
                                + trace.substring(0, Math.min(trace.length(), 1500)).replace('\n', '|'));
                        FileOutputStream out = new FileOutputStream(crashFile(context));
                        out.write(drain(CHUNK_CHARS * 4).getBytes("UTF-8"));
                        out.close();
                    }
                } catch (Throwable ignored) { }
                if (previous != null) previous.uncaughtException(thread, error);
            }
        });
    }

    static void restoreCrash(Context context) {
        try {
            File f = crashFile(context);
            if (!f.exists()) return;
            byte[] data = new byte[(int) Math.min(f.length(), 2000000)];
            FileInputStream in = new FileInputStream(f);
            int n = in.read(data);
            in.close();
            f.delete();
            addRaw("--- recovered from previous crash ---\n" + new String(data, 0, Math.max(n, 0), "UTF-8"));
        } catch (Throwable t) {
            Log.w(TAG, "restoreCrash failed", t);
        }
    }

    private static File crashFile(Context c) { return new File(c.getCacheDir(), "diag-crash.txt"); }
}
