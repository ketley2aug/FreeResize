package com.freesize.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Bundle;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.RemoteException;
import android.util.Log;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

/** Black stage with the target app drawn in a resizable window in the middle. */
public class HostActivity extends Activity implements SurfaceHolder.Callback {
    static final String EXTRA_COMPONENT = "component";
    private static final String TAG = "FreeSize";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private FrameLayout stage;
    private SurfaceView surfaceView;
    private OptionsMenu menu;
    private SharedPreferences prefs;
    private String component;

    private IResizeService service;
    private Shizuku.UserServiceArgs serviceArgs;
    private boolean surfaceReady;
    private boolean displayCreated; // only touched on the main thread

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final InputConfig cfg = new InputConfig();
    private InputRouter router;
    private InputMenu inputMenu;
    private volatile int targetDisplay = -1;
    private int backMode;                 // 0 idle, 1 pending (down, undecided), 2 long fired, 3 suppressed
    private long lastBackKeyAt;
    private final Runnable backLong = new Runnable() {
        @Override public void run() {
            if (backMode == 1) {
                backMode = 2;
                Diag.add("BACK long-press recognised -> open panel");
                showMenu();
            }
        }
    };

    private int ratioW;
    private int ratioH;
    private int percent;
    private boolean scaleContent;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = IResizeService.Stub.asInterface(binder);
            Diag.add("HOST service connected");
            pushDiag();
            syncDisplay();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            displayCreated = false;
            if (!isFinishing()) fail("The Shizuku service stopped");
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        component = getIntent().getStringExtra(EXTRA_COMPONENT);
        prefs = getSharedPreferences("window", MODE_PRIVATE);
        ratioW = prefs.getInt(component + "/w", 0);
        ratioH = prefs.getInt(component + "/h", 0);
        percent = prefs.getInt(component + "/percent", 80);
        scaleContent = prefs.getBoolean(component + "/scale", true);
        cfg.load(prefs, component);
        router = new InputRouter(this);
        Diag.restoreCrash(this);
        Diag.installCrashHandler(this);

        stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.BLACK);

        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(this);
        surfaceView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                pointer(event);
                return true;
            }
        });
        // Hover, scroll and mouse button press/release arrive as generic motion events.
        surfaceView.setOnGenericMotionListener(new View.OnGenericMotionListener() {
            @Override
            public boolean onGenericMotion(View v, MotionEvent event) {
                if ((event.getSource() & InputDevice.SOURCE_CLASS_POINTER) == 0) return false;
                pointer(event);
                return true;
            }
        });
        stage.addView(surfaceView, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));

        // Touches on the window are consumed above, so this only fires on the black area.
        stage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showMenu();
                return true;
            }
        });

        menu = new OptionsMenu(this);
        stage.addView(menu.view, new FrameLayout.LayoutParams(-1, -1));
        inputMenu = new InputMenu(this);
        stage.addView(inputMenu.view, new FrameLayout.LayoutParams(-1, -1));

        // Keep the window clear of the camera cutout.
        stage.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets cut = insets.getInsets(WindowInsets.Type.displayCutout());
                v.setPadding(cut.left, cut.top, cut.right, cut.bottom);
                return insets;
            }
        });
        // Recompute after rotation, folding, etc.
        stage.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b,
                                       int ol, int ot, int or, int ob) {
                stage.post(new Runnable() {
                    @Override public void run() { applySize(); }
                });
            }
        });
        setContentView(stage);
        hideSystemBars();

        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
                    @Override public void onBackInvoked() { handleBack(); }
                });

        serviceArgs = new Shizuku.UserServiceArgs(
                new ComponentName(getPackageName(), ResizeService.class.getName()))
                .daemon(false)
                .processNameSuffix("resize")
                .version(3);
        try {
            Shizuku.bindUserService(serviceArgs, connection);
        } catch (RuntimeException e) {
            fail("Shizuku is not ready: " + e.getMessage());
            return;
        }
        Toast.makeText(this, "Long-press the black area for options. At full size, use Back.",
                Toast.LENGTH_LONG).show();
    }

    private void hideSystemBars() {
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller == null) return;
        controller.setSystemBarsBehavior(
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        controller.hide(WindowInsets.Type.systemBars());
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Diag.add("HOST window focus=" + hasFocus);
        if (!hasFocus) {
            cancelBack();
            if (router != null) router.cancelAll();
        }
        if (hasFocus) hideSystemBars();
    }

    private int availableWidth() {
        return stage.getWidth() - stage.getPaddingLeft() - stage.getPaddingRight();
    }

    private int availableHeight() {
        return stage.getHeight() - stage.getPaddingTop() - stage.getPaddingBottom();
    }

    int[] windowSize(int forPercent) {
        return Sizing.window(availableWidth(), availableHeight(), ratioW, ratioH, forPercent);
    }

    int percent() { return percent; }
    int ratioW() { return ratioW; }
    int ratioH() { return ratioH; }
    boolean scaleContent() { return scaleContent; }

    void setWindow(int newRatioW, int newRatioH, int newPercent, boolean newScale) {
        ratioW = newRatioW;
        ratioH = newRatioH;
        percent = newPercent;
        scaleContent = newScale;
        prefs.edit()
                .putInt(component + "/w", ratioW)
                .putInt(component + "/h", ratioH)
                .putInt(component + "/percent", percent)
                .putBoolean(component + "/scale", scaleContent)
                .apply();
        applySize();
        syncDisplay(); // density may change while the pixel size does not
    }

    /** Resizes the on-screen view; surfaceChanged then resizes the virtual display. */
    private void applySize() {
        if (availableWidth() <= 0 || availableHeight() <= 0) return;
        int[] size = windowSize(percent);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surfaceView.getLayoutParams();
        if (lp.width != size[0] || lp.height != size[1]) {
            lp.width = size[0];
            lp.height = size[1];
            surfaceView.setLayoutParams(lp);
        }
    }

    /** Brings the virtual display in line with the current surface, creating it if needed. */
    private void syncDisplay() {
        final IResizeService target = service;
        if (target == null || !surfaceReady) return;
        final SurfaceHolder holder = surfaceView.getHolder();
        final int width = holder.getSurfaceFrame().width();
        final int height = holder.getSurfaceFrame().height();
        // Wait until layout has given the surface its real size.
        int[] wanted = windowSize(percent);
        if (width != wanted[0] || height != wanted[1]) return;

        final int dpi = Sizing.density(
                getResources().getConfiguration().densityDpi, percent, scaleContent);
        final boolean create = !displayCreated;
        displayCreated = true;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    if (create) {
                        targetDisplay = target.createDisplay(holder.getSurface(), width, height, dpi, ownFocus());
                        report(target.launch(component, false));
                    } else {
                        target.resizeDisplay(width, height, dpi);
                        target.setSurface(holder.getSurface());
                    }
                } catch (RemoteException | RuntimeException e) {
                    Log.e(TAG, "display update failed", e);
                    report(e.toString());
                }
            }
        });
    }

    private void report(final String error) {
        if (error == null) return;
        runOnUiThread(new Runnable() {
            @Override public void run() { fail(error); }
        });
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    /** Sends a touch to the app, using coordinates relative to the window. */
    private void forward(MotionEvent event) {
        if (service == null || !displayCreated) return;
        int count = event.getPointerCount();
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[count];
        for (int i = 0; i < count; i++) {
            props[i] = new MotionEvent.PointerProperties();
            coords[i] = new MotionEvent.PointerCoords();
            event.getPointerProperties(i, props[i]);
            event.getPointerCoords(i, coords[i]);
        }
        // Rebuilt from scratch so no screen offset from our window leaks through.
        // Device id, source, buttons, precision and edge flags are kept from the real event.
        MotionEvent copy = MotionEvent.obtain(event.getDownTime(), event.getEventTime(),
                event.getAction(), count, props, coords, event.getMetaState(),
                event.getButtonState(), event.getXPrecision(), event.getYPrecision(),
                event.getDeviceId(), event.getEdgeFlags(), event.getSource(), 0);
        Diag.motion("in ", event, -1, "");
        inject(copy, event.getActionButton());
        copy.recycle();
    }

    /** Entry for both touch and generic motion events. */
    private void pointer(MotionEvent event) {
        try {
            if (router != null && router.handlePointer(event)) return;
        } catch (RuntimeException e) {
            Diag.err("router pointer", e);
        }
        forward(event);
    }

    /** Sends one event to the virtual display. Used by native forwarding and the router. */
    void inject(MotionEvent ev, int actionButton) {
        IResizeService s = service;
        if (s == null || !displayCreated) return;
        Diag.motion("out", ev, targetDisplay, "");
        try {
            s.injectMotion(ev, actionButton);
        } catch (RemoteException e) {
            Log.e(TAG, "motion not sent", e);
            Diag.err("injectMotion", e);
        }
    }

    /**
     * Keys. Back is handled here exclusively (short/long press state machine); D-pad may be
     * translated by the router; everything else is forwarded to the hosted app.
     * Keys routed by Android straight to the virtual display never reach this method.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_BACK) return backKey(event);
        boolean menuOpen = menu.isShowing() || inputMenu.isShowing();
        if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_SETTINGS) {
            // Alternative panel shortcut for remotes/keyboards with a Menu key.
            if (!menuOpen && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                Diag.key("in ", event, -1, "-> open panel");
                showMenu();
            }
            return !menuOpen;
        }
        if (service != null && displayCreated && !menuOpen) {
            Diag.key("in ", event, -1, "");
            try {
                if (router != null && router.handleKey(event)) return true;
                if (forwardable(event)) {
                    service.injectKey(new KeyEvent(event));
                    return true;
                }
            } catch (RemoteException | RuntimeException e) {
                Diag.err("key", e);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    /** Short press: exactly one Back to the app. Long press: open panel, send nothing. */
    private boolean backKey(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        Diag.key("in ", e, -1, "state=" + backMode);
        lastBackKeyAt = SystemClock.uptimeMillis();
        if (down) {
            if (e.getRepeatCount() == 0) {
                if (menu.isShowing() || inputMenu.isShowing()) {
                    dismissMenus();
                    backMode = 3;
                    Diag.add("BACK down with panel open -> dismiss panel, nothing sent to app");
                } else {
                    backMode = 1;
                    handler.removeCallbacks(backLong);
                    handler.postDelayed(backLong, cfg.backMs);
                }
            }
            return true; // repeats consumed
        }
        handler.removeCallbacks(backLong);
        boolean cancelled = (e.getFlags() & KeyEvent.FLAG_CANCELED) != 0;
        if (backMode == 1 && !cancelled) {
            Diag.add("BACK short press -> one Back to app");
            sendBack();
        }
        backMode = 0;
        return true;
    }

    private void cancelBack() {
        handler.removeCallbacks(backLong);
        backMode = 0;
    }

    private void dismissMenus() {
        if (inputMenu.isShowing()) inputMenu.hide(); else menu.hide();
    }

    private boolean anyMenu() { return menu.isShowing() || inputMenu.isShowing(); }

    void showMenu() {
        if (router != null) router.cancelAll();
        menu.show();
    }

    void openInputMenu() {
        if (router != null) router.cancelAll();
        inputMenu.show();
    }

    InputConfig config() { return cfg; }

    void inputChanged() {
        cfg.save(prefs, component);
        if (router != null) router.cancelAll();
    }

    int displayWidth() { return surfaceView.getWidth(); }
    int displayHeight() { return surfaceView.getHeight(); }
    float density() { return getResources().getDisplayMetrics().density; }

    /** 0 = Auto (own-focus display flag on Android 14+), 1 = force on, 2 = force off. */
    int ownFocusMode() { return prefs.getInt("ownFocusMode", 0); }

    void setOwnFocusMode(int mode) { prefs.edit().putInt("ownFocusMode", mode).apply(); }

    private boolean ownFocus() {
        int m = ownFocusMode();
        return m == 1 || (m == 0 && android.os.Build.VERSION.SDK_INT >= 34);
    }

    /** Opens the normal Android Home screen on the physical display; the hosted app keeps running. */
    void goHome() {
        Diag.add("HOME panel action");
        try {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Diag.err("goHome", e);
        }
    }

    /** Evidence for display-focus analysis. Safe, read-only, runs only when asked. */
    void captureFocus(final String tag) {
        final IResizeService s = service;
        if (s == null) return;
        try {
            worker.execute(new Runnable() {
                @Override public void run() {
                    try {
                        Diag.addAlways("FOCUS [" + tag + "] host window focus=" + hasWindowFocus());
                        for (String line : s.focusReport().split("\n")) Diag.addAlways("FOCUS " + line);
                    } catch (Throwable t) {
                        Diag.err("focusReport", t);
                    }
                }
            });
        } catch (RuntimeException ignored) { }
    }

    void captureFocusDelayed() {
        captureFocus("now");
        Toast.makeText(this, "Captured. Click inside the app; capturing again in 8 s. Export from the main screen.",
                Toast.LENGTH_LONG).show();
        handler.postDelayed(new Runnable() {
            @Override public void run() { captureFocus("8 s later"); }
        }, 8000);
    }

    private static boolean forwardable(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_APP_SWITCH:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
                return false;
            default:
                return (e.getFlags() & KeyEvent.FLAG_CANCELED) == 0;
        }
    }

    boolean logging() { return Diag.enabled; }

    void toggleLog() {
        Diag.enabled = !Diag.enabled;
        if (!Diag.enabled) pullServiceLog();
        pushDiag();
        Diag.add("HOST logging on");
    }

    private void pushDiag() {
        try {
            if (service != null) service.setDiag(Diag.enabled);
        } catch (RemoteException e) {
            Log.w(TAG, "setDiag failed", e);
        }
    }

    private void pullServiceLog() {
        try {
            // Small chunks keep every Binder reply far below the transaction limit.
            for (int i = 0; service != null && i < 100; i++) {
                String chunk = service.drainDiag(Diag.CHUNK_CHARS);
                if (chunk == null || chunk.isEmpty()) break;
                Diag.addRaw(chunk);
            }
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "drainDiag failed", e);
        }
    }

    void sendBack() {
        if (service == null) return;
        try {
            service.pressBack();
        } catch (RemoteException e) {
            Log.e(TAG, "back not sent", e);
        }
    }

    void restartApp() {
        final IResizeService target = service;
        if (target == null) return;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    report(target.launch(component, true));
                } catch (RemoteException e) {
                    report(e.toString());
                }
            }
        });
    }

    /** Android's Back callback (gesture / nav-bar Back). Key Backs are consumed before this. */
    private void handleBack() {
        if (SystemClock.uptimeMillis() - lastBackKeyAt < 400) return; // already handled as a key
        if (anyMenu()) {
            dismissMenus();
            return;
        }
        sendBack();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        surfaceReady = true;
        syncDisplay();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        if (router != null) router.cancelAll();
        surfaceReady = false;
        final IResizeService target = service;
        if (target == null || !displayCreated) return;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    target.setSurface(null);
                } catch (RemoteException e) {
                    Log.e(TAG, "setSurface failed", e);
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (router != null) router.cancelAll();
        pullServiceLog();
        service = null;
        worker.shutdown();
        try {
            // remove = true ends the service, which releases the display.
            if (serviceArgs != null) Shizuku.unbindUserService(serviceArgs, connection, true);
        } catch (RuntimeException e) {
            Log.w(TAG, "unbind failed", e);
        }
        super.onDestroy();
    }
}
