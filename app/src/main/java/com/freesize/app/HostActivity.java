package com.freesize.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.IBinder;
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

        stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.BLACK);

        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(this);
        surfaceView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                forward(event);
                return true;
            }
        });
        // Hover, scroll and mouse button press/release arrive as generic motion events.
        surfaceView.setOnGenericMotionListener(new View.OnGenericMotionListener() {
            @Override
            public boolean onGenericMotion(View v, MotionEvent event) {
                if ((event.getSource() & InputDevice.SOURCE_CLASS_POINTER) == 0) return false;
                forward(event);
                return true;
            }
        });
        stage.addView(surfaceView, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));

        // Touches on the window are consumed above, so this only fires on the black area.
        stage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                menu.show();
                return true;
            }
        });

        menu = new OptionsMenu(this);
        stage.addView(menu.view, new FrameLayout.LayoutParams(-1, -1));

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
                .version(2);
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
                        target.createDisplay(holder.getSurface(), width, height, dpi);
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
        Diag.motion("in ", event, "");
        Diag.motion("out", copy, "");
        try {
            service.injectMotion(copy, event.getActionButton());
        } catch (RemoteException e) {
            Log.e(TAG, "touch not sent", e);
            Diag.err("injectMotion", e);
        }
        copy.recycle();
    }

    /** D-pad and keyboard keys go to the hosted app; Back/Home/volume stay with the system. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (service != null && displayCreated && !menu.isShowing() && forwardable(event)) {
            Diag.key("in ", event, "");
            try {
                service.injectKey(new KeyEvent(event));
                return true;
            } catch (RemoteException e) {
                Diag.err("injectKey", e);
            }
        }
        return super.dispatchKeyEvent(event);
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
            if (service != null) Diag.addRaw(service.drainDiag());
        } catch (RemoteException e) {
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

    private void handleBack() {
        if (menu.isShowing()) {
            menu.hide();
            return;
        }
        // With too little black area to long-press, Back opens the menu instead.
        int minimum = Math.round(48 * getResources().getDisplayMetrics().density);
        boolean roomToPress = (availableWidth() - surfaceView.getWidth()) / 2 >= minimum
                || (availableHeight() - surfaceView.getHeight()) / 2 >= minimum;
        if (roomToPress) sendBack(); else menu.show();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        surfaceReady = true;
        syncDisplay();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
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
