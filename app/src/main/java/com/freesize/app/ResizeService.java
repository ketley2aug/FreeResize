package com.freesize.app;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Shizuku user service. Owns a virtual display that draws into the surface the app
 * hands over, starts the target app on it, and forwards touch/back input.
 */
public class ResizeService extends IResizeService.Stub {
    @Override public android.os.IBinder openSession() { return new ResizeService(context); }
    private static final String TAG = "FreeSize";

    // Some of these DisplayManager flags are hidden, so the values are spelled out.
    private static final int PUBLIC = 1;
    private static final int OWN_CONTENT_ONLY = 1 << 3;
    private static final int SUPPORTS_TOUCH = 1 << 6;
    private static final int DESTROY_CONTENT_ON_REMOVAL = 1 << 8;
    private static final int TRUSTED = 1 << 10;
    private static final int OWN_FOCUS = 1 << 14; // Android 14+

    private final Context context;
    private VirtualDisplay display;
    private volatile int displayId = -1;

    private Object inputManager;
    private Method injectMethod;
    private Method setDisplayIdMethod;

    /** Used by Shizuku v13+. */
    public ResizeService(Context context) {
        this.context = new ShellContext(context);
    }

    @Override
    public synchronized int createDisplay(Surface surface, int width, int height, int dpi, boolean ownFocus) {
        releaseDisplay();
        int flags = PUBLIC | OWN_CONTENT_ONLY | SUPPORTS_TOUCH
                | DESTROY_CONTENT_ON_REMOVAL | TRUSTED;
        if (ownFocus) flags |= OWN_FOCUS;
        Diag.add("SVC  createDisplay sdk=" + Build.VERSION.SDK_INT + " ownFocus=" + ownFocus
                + " flags=0x" + Integer.toHexString(flags));
        try {
            Constructor<DisplayManager> constructor =
                    DisplayManager.class.getDeclaredConstructor(Context.class);
            constructor.setAccessible(true);
            DisplayManager manager = constructor.newInstance(context);
            display = manager.createVirtualDisplay("FreeSize", width, height, dpi, surface, flags);
        } catch (Exception e) {
            Log.e(TAG, "createDisplay failed", e);
            throw new IllegalStateException("Could not create display: " + e);
        }
        displayId = display.getDisplay().getDisplayId();
        // Let portrait-only or landscape-only apps fill the window instead of letterboxing.
        run("wm", "set-ignore-orientation-request", "-d", String.valueOf(displayId), "true");
        return displayId;
    }

    @Override
    public synchronized void resizeDisplay(int width, int height, int dpi) {
        Diag.add("SVC resize id="+displayId+" "+width+"x"+height+" dpi="+dpi);
        if (display != null) display.resize(width, height, dpi);
    }

    @Override
    public synchronized void setSurface(Surface surface) {
        if (display != null) display.setSurface(surface);
    }

    @Override
    public synchronized void releaseDisplay() {
        if (display != null) {
            Diag.add("SVC release id="+displayId);
            display.release();
            display = null;
            displayId = -1;
        }
    }

    @Override
    public synchronized String launch(String component, boolean forceStop) {
        if (display == null) return "No display";
        // Arguments are passed as an array, so nothing is interpreted by a shell.
        String output = run("am", "start", forceStop ? "-S" : "-W",
                "--display", String.valueOf(displayId),
                "-a", "android.intent.action.MAIN",
                "-c", "android.intent.category.LAUNCHER",
                "-f", "0x10000000", // FLAG_ACTIVITY_NEW_TASK
                "-n", component);
        boolean failed = output.contains("Error:") || output.contains("SecurityException")
                || output.contains("Exception occurred");
        failed |= output.contains("Status: timeout") || output.contains("Error type");
        Diag.add("SVC launch display="+displayId+" restart="+forceStop+" success="+!failed);
        return failed ? "Android could not launch this app on the selected display." : null;
    }

    private static String run(String... command) {
        StringBuilder out = new StringBuilder();
        try {
            java.lang.Process process =
                    new ProcessBuilder(command).redirectErrorStream(true).start();
            BufferedReader reader =
                    new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) out.append(line).append('\n');
            if(process.waitFor()!=0)out.append("Error: command failed");
        } catch (IOException e) {
            out.append("Error: ").append(e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return out.toString();
    }

    @Override
    public void injectMotion(MotionEvent event, int actionButton) {
        if (displayId >= 0) {
            try {
                // Hidden setter; keeps ACTION_BUTTON_PRESS/RELEASE information.
                MotionEvent.class.getMethod("setActionButton", int.class).invoke(event, actionButton);
            } catch (Exception e) {
                Diag.err("setActionButton", e);
            }
            boolean ok = inject(event);
            Diag.motion("svc", event, displayId, "inject=" + (ok ? "ok" : "FAILED"));
        } else {
            Diag.motion("svc", event, displayId, "dropped(no display)");
        }
        event.recycle();
    }

    @Override
    public void injectKey(KeyEvent event) {
        if (displayId >= 0) {
            boolean ok = inject(event);
            Diag.key("svc", event, displayId, "inject=" + (ok ? "ok" : "FAILED"));
        } else {
            Diag.key("svc", event, displayId, "dropped(no display)");
        }
    }

    @Override
    public void setDiag(boolean on) {
        Diag.enabled = on;
        if (on) Diag.add("SVC  logging on, display=" + displayId);
    }

    /** Read-only snapshot of focus-related dumpsys lines (filtered; no window contents). */
    @Override
    public String focusReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("sdk=").append(Build.VERSION.SDK_INT).append(" release=").append(Build.VERSION.RELEASE)
                .append(" device=").append(Build.MANUFACTURER).append('/').append(Build.MODEL)
                .append(" virtualDisplayId=").append(displayId).append('\n');
        filtered(sb, "window", new String[]{"mCurrentFocus", "mFocusedApp", "mTopFocusedDisplayId",
                "mFocusedDisplayId", "mFocusedWindow", "Display #"}, 60);
        filtered(sb, "input", new String[]{"FocusedDisplayId", "FocusedApplications", "FocusedWindows",
                "focusedApplication", "focusedWindow"}, 60);
        filtered(sb, "activity activities", new String[]{"ResumedActivity", "mFocusedRootTask",
                "mFocusedTask", "topResumedActivity", "Display #"}, 60);
        filtered(sb, "display", new String[]{"FreeSize", "mOwnFocus", "OWN_FOCUS"}, 40);
        return sb.toString();
    }

    private static void filtered(StringBuilder sb, String what, String[] keys, int maxLines) {
        sb.append("== dumpsys ").append(what).append('\n');
        try {
            String[] cmd = ("dumpsys " + what).split(" ");
            java.lang.Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            int kept = 0;
            while ((line = r.readLine()) != null) {
                if (kept >= maxLines) continue; // keep draining so the process can exit
                for (String k : keys) {
                    if (line.contains(k)) {
                        line = line.trim();
                        sb.append(line.length() > 240 ? line.substring(0, 240) : line).append('\n');
                        kept++;
                        break;
                    }
                }
            }
            p.waitFor();
        } catch (Exception e) {
            sb.append("unavailable: ").append(e).append('\n');
        }
    }

    @Override
    public String drainDiag(int maxChars) {
        return Diag.drain(Math.min(maxChars, Diag.CHUNK_CHARS));
    }

    @Override
    public void pressBack() {
        if (displayId < 0) return;
        long now = SystemClock.uptimeMillis();
        int[] actions = {KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP};
        for (int action : actions) {
            inject(new KeyEvent(now, now, action, KeyEvent.KEYCODE_BACK, 0, 0,
                    KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_FROM_SYSTEM,
                    InputDevice.SOURCE_KEYBOARD));
        }
    }

    /** InputManager injection is hidden API; reflection is unrestricted in this process. */
    private boolean inject(InputEvent event) {
        try {
            if (injectMethod == null) {
                Class<?> type;
                try {
                    type = Class.forName("android.hardware.input.InputManagerGlobal");
                } catch (ClassNotFoundException e) {
                    type = Class.forName("android.hardware.input.InputManager");
                }
                inputManager = type.getDeclaredMethod("getInstance").invoke(null);
                injectMethod = type.getMethod("injectInputEvent", InputEvent.class, int.class);
                setDisplayIdMethod = InputEvent.class.getMethod("setDisplayId", int.class);
            }
            setDisplayIdMethod.invoke(event, displayId);
            Object result = injectMethod.invoke(inputManager, event, 0 /* async */);
            return !(result instanceof Boolean) || (Boolean) result;
        } catch (Exception e) {
            Log.e(TAG, "inject failed", e);
            Diag.err("inject", e);
            return false;
        }
    }

    @Override
    public void destroy() {
        releaseDisplay();
        System.exit(0);
    }
}
