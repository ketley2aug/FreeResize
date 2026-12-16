package com.freesize.app;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Bounded in-memory input log. Off by default. One copy lives in each process
 * (app and Shizuku service); the app pulls the service's lines when it stops.
 * Never records typed characters: printing keys are logged without their key code.
 */
final class Diag {
    static final int MAX_LINES = 3000;
    static volatile boolean enabled;

    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

    static synchronized void add(String text) {
        if (!enabled) return;
        LINES.addLast(TIME.format(new Date()) + " " + text);
        while (LINES.size() > MAX_LINES) LINES.removeFirst();
    }

    static synchronized int size() { return LINES.size(); }

    static synchronized void clear() { LINES.clear(); }

    static synchronized String drain() {
        StringBuilder sb = new StringBuilder();
        for (String l : LINES) sb.append(l).append('\n');
        LINES.clear();
        return sb.toString();
    }

    /** Re-adds lines from the service. Bypasses the enabled check so late drains are kept. */
    static synchronized void addRaw(String block) {
        if (block == null || block.isEmpty()) return;
        for (String l : block.split("\n")) if (!l.isEmpty()) LINES.addLast(l);
        while (LINES.size() > MAX_LINES) LINES.removeFirst();
    }

    /** Full text sorted by time (host and service lines share a sortable timestamp). */
    static synchronized String export(String header) {
        String[] all = LINES.toArray(new String[0]);
        java.util.Arrays.sort(all);
        StringBuilder sb = new StringBuilder(header).append('\n');
        for (String l : all) sb.append(l).append('\n');
        return sb.toString();
    }

    static void err(String where, Throwable t) {
        add("ERR  " + where + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
    }

    /** Moves are sampled (1 in 10, chosen by event time so every stage logs the same ones). */
    static void motion(String stage, MotionEvent e, String extra) {
        if (!enabled) return;
        int a = e.getActionMasked();
        if ((a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_HOVER_MOVE)
                && e.getEventTime() % 10 != 0) return;
        InputDevice d = e.getDevice();
        add(String.format(Locale.US,
                "MOT %s dev=%d(%s) src=0x%x act=%s actBtn=%d btns=0x%x tool=%d ptrs=%d "
                        + "x=%.1f y=%.1f vscroll=%.2f hscroll=%.2f meta=0x%x disp=%d down=%d t=%d %s",
                stage, e.getDeviceId(), d == null ? "?" : d.getName(), e.getSource(),
                MotionEvent.actionToString(e.getAction()), e.getActionButton(), e.getButtonState(),
                e.getToolType(0), e.getPointerCount(), e.getX(), e.getY(),
                e.getAxisValue(MotionEvent.AXIS_VSCROLL), e.getAxisValue(MotionEvent.AXIS_HSCROLL),
                e.getMetaState(), e.getDisplayId(), e.getDownTime(), e.getEventTime(), extra));
    }

    static void key(String stage, KeyEvent e, String extra) {
        if (!enabled) return;
        InputDevice d = e.getDevice();
        String code = e.isPrintingKey() ? "CHAR(hidden)" : KeyEvent.keyCodeToString(e.getKeyCode());
        add(String.format(Locale.US, "KEY %s dev=%d(%s) src=0x%x %s act=%s repeat=%d meta=0x%x flags=0x%x disp=%d %s",
                stage, e.getDeviceId(), d == null ? "?" : d.getName(), e.getSource(), code,
                e.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" : "UP", e.getRepeatCount(),
                e.getMetaState(), e.getFlags(), e.getDisplayId(), extra));
    }
}
