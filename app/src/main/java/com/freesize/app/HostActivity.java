package com.freesize.app;

import android.content.pm.ActivityInfo;
import android.graphics.drawable.Drawable;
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
public class HostActivity extends BaseActivity implements SurfaceHolder.Callback {
    static final String EXTRA_COMPONENT = "component";
    private static final String TAG = "FreeSize";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private FrameLayout stage;
    private SurfaceView surfaceView;
    private ControlPanel menu;
    private ShortcutPanel shortcutPanel;
    private PositionPanel positionPanel;
    private float posX = Position.CENTER, posY = Position.CENTER;
    private String lastInsets = "";
    private String appLabel;
    private Drawable appIcon;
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
    private long lastBackKeyAt;
    private long lastShortcutAt;
    private boolean scMouse;
    private final HotspotGesture hotspot = new HotspotGesture();
    private final java.util.ArrayList<MotionEvent> hotBuf = new java.util.ArrayList<>();
    private View hotPreview;
    private final Runnable hotTimer = new Runnable() {
        @Override public void run() {
            if (hotspot.timer()) {
                Diag.add("HOT  recognised after " + Shortcuts.holdMs + " ms -> open panel");
                recycleHot();
                showMenu("corner hotspot");
            }
        }
    };
    private final Runnable removePreview = new Runnable() {
        @Override public void run() {
            clearPreview();
            if (shortcutPanel != null) shortcutPanel.show();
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
        Prefs.migrate(this);
        Shortcuts.load(this);
        prefs = Prefs.get(this);
        ratioW = prefs.getInt(component + "/w", Prefs.DEFAULT_RATIO_W);
        ratioH = prefs.getInt(component + "/h", Prefs.DEFAULT_RATIO_H);
        percent = prefs.getInt(component + "/percent", Prefs.DEFAULT_PERCENT);
        posX = Prefs.getPos(prefs, component, true);
        posY = Prefs.getPos(prefs, component, false);
        try {
            ActivityInfo ai = getPackageManager().getActivityInfo(
                    ComponentName.unflattenFromString(component), 0);
            appLabel = ai.loadLabel(getPackageManager()).toString();
            appIcon = ai.loadIcon(getPackageManager());
        } catch (Exception e) {
            appLabel = component;
        }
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
        stage.addView(surfaceView, new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.LEFT));

        // Touches on the window are consumed above, so this only fires on the black area.
        stage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showMenu("black-area long press");
                return true;
            }
        });

        menu = new ControlPanel(this);
        stage.addView(menu.view, new FrameLayout.LayoutParams(-1, -1));
        inputMenu = new InputMenu(this);
        stage.addView(inputMenu.view, new FrameLayout.LayoutParams(-1, -1));
        shortcutPanel = new ShortcutPanel(this);
        stage.addView(shortcutPanel.view, new FrameLayout.LayoutParams(-1, -1));
        positionPanel = new PositionPanel(this);
        stage.addView(positionPanel.view, new FrameLayout.LayoutParams(-1, -1));

        // Content area = display minus camera cutout, and (Immersive Mode) minus any system bar that is showing.
        stage.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                boolean imm = BaseActivity.immersive(HostActivity.this);
                Insets cut = insets.getInsets(WindowInsets.Type.displayCutout());
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                Insets use = imm ? insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()) : cut;
                v.setPadding(use.left, use.top, use.right, use.bottom);
                if (Diag.enabled) {
                    String now = "bars=" + bars.left + "," + bars.top + "," + bars.right + "," + bars.bottom
                            + " cutout=" + cut.left + "," + cut.top + "," + cut.right + "," + cut.bottom + " immersive=" + imm;
                    if (!now.equals(lastInsets)) {
                        lastInsets = now;
                        Diag.add("INSETS " + now + " -> padding " + use.left + "," + use.top + "," + use.right + "," + use.bottom);
                    }
                }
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
        applyBars();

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
        Toast.makeText(this, "Long-press the black area for options.",
                Toast.LENGTH_LONG).show();
    }

    /** Host keeps the validated v1.3 hide-bars behaviour when Immersive Mode is off. */
    @Override protected boolean legacyHide() { return true; }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Diag.add("HOST window focus=" + hasFocus);
        if (!hasFocus) {
            cancelInput();
        }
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

    /** Applies a size/ratio change, warning first if it would leave no black area and no backup shortcut. */
    void requestWindow(final int rw, final int rh, final int pct, final boolean scale) {
        int aw = availableWidth(), ah = availableHeight(), min = Ui.dp(this, 24);
        int[] now = windowSize(percent);
        int[] next = Sizing.window(aw, ah, rw, rh, pct);
        boolean hadBlack = Sizing.hasBlackArea(aw, ah, now[0], now[1], min);
        boolean willHave = Sizing.hasBlackArea(aw, ah, next[0], next[1], min);
        if (!hadBlack || willHave || Shortcuts.anyEnabled()) {
            setWindow(rw, rh, pct, scale);
            menu.refresh();
            return;
        }
        Diag.add("WARN fullscreen change needs confirmation");
        Ui.dialog(this, "No black area left",
                "At this size there is no black border to long-press, and no other menu shortcut is turned on. "
                        + "Home still works, but you may not be able to reopen this panel. "
                        + "Remote-button shortcuts are not guaranteed to work with every remote.",
                new String[]{"Turn on corner hotspot and continue", "Set up remote button", "Continue anyway", "Cancel"},
                new Runnable[]{
                        new Runnable() { @Override public void run() {
                            Shortcuts.hotspotOn = true;
                            Shortcuts.saveHotspot(HostActivity.this);
                            setWindow(rw, rh, pct, scale);
                            menu.refresh();
                        } },
                        new Runnable() { @Override public void run() { menu.refresh(); openShortcutPanel(); } },
                        new Runnable() { @Override public void run() { setWindow(rw, rh, pct, scale); menu.refresh(); } },
                        new Runnable() { @Override public void run() { menu.refresh(); } }},
                -1);
    }

    String appLabel() { return appLabel; }
    Drawable appIcon() { return appIcon; }
    float displayAspect() { return availableHeight() > 0 ? (float) availableWidth() / availableHeight() : 1.78f; }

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
        logGeometry("window changed");
        syncDisplay(); // density may change while the pixel size does not
    }

    /**
     * Resizes AND positions the on-screen view; surfaceChanged then resizes the virtual display. Touch coordinates
     * reach us relative to this view, so a different origin never changes what the hosted app receives.
     */
    private void applySize() {
        int aw = availableWidth(), ah = availableHeight();
        if (aw <= 0 || ah <= 0) return;
        int[] size = windowSize(percent);
        int[] o = Position.origin(aw, ah, size[0], size[1], posX, posY);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surfaceView.getLayoutParams();
        if (lp.width != size[0] || lp.height != size[1] || lp.leftMargin != o[0] || lp.topMargin != o[1]) {
            lp.width = size[0];
            lp.height = size[1];
            lp.leftMargin = o[0];
            lp.topMargin = o[1];
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            cancelInput(); // geometry changed: finish any gesture in progress so nothing is left pressed
            surfaceView.setLayoutParams(lp);
            logGeometry("layout");
        }
    }

    /** Diagnostics only (bounded, off by default): display bounds, window, origin, position and hotspot geometry. */
    private void logGeometry(String why) {
        if (!Diag.enabled) return;
        int aw = availableWidth(), ah = availableHeight();
        int[] size = windowSize(percent);
        int[] o = Position.origin(aw, ah, size[0], size[1], posX, posY);
        float[] hr = hotspotRect();
        Diag.add("GEOM " + why + " avail=" + aw + "x" + ah + " window=" + size[0] + "x" + size[1]
                + " origin=" + o[0] + "," + o[1] + " pos=" + String.format(java.util.Locale.US, "%.3f,%.3f", posX, posY)
                + " preset=" + positionName() + " free=" + Math.max(0, aw - size[0]) + "x" + Math.max(0, ah - size[1])
                + " clamped=" + (Math.round(Math.max(0, aw - size[0]) * posX) != o[0] || Math.round(Math.max(0, ah - size[1]) * posY) != o[1])
                + " black=" + Sizing.hasBlackArea(aw, ah, size[0], size[1], Ui.dp(this, 24))
                + " hotspot=" + Math.round(hr[0]) + "," + Math.round(hr[1]) + "-" + Math.round(hr[2]) + "," + Math.round(hr[3])
                + " immersive=" + BaseActivity.immersive(this) + " ratio=" + ratioW + ":" + ratioH + " pct=" + percent);
    }

    // ---- window position (normalised fractions of the free space; saved per app) ----
    float posX() { return posX; }
    float posY() { return posY; }

    void setPosition(float nx, float ny, boolean persist) {
        posX = Position.clamp01(nx);
        posY = Position.clamp01(ny);
        if (persist) {
            Prefs.setPos(prefs, component, posX, posY);
            Diag.add("POS  saved " + positionName() + " " + String.format(java.util.Locale.US, "%.3f,%.3f", posX, posY));
        }
        applySize();
        if (menu != null) menu.refresh();
    }

    int positionPreset() { return Position.presetOf(posX, posY); }

    String positionName() {
        int p = positionPreset();
        return p < 0 ? "Custom" : Position.PRESET_NAMES[p];
    }

    String positionNote() {
        int aw = availableWidth(), ah = availableHeight();
        int[] s = windowSize(percent);
        boolean fx = aw - s[0] <= 0, fy = ah - s[1] <= 0;
        if (fx && fy) return "The window fills the display, so there is nothing to move. Your saved position returns when it is smaller.";
        if (fx) return "The window fills the width, so only vertical position applies.";
        if (fy) return "The window fills the height, so only horizontal position applies.";
        return "Pick a spot, or fine-tune with the sliders.";
    }

    /** Window size as a fraction of the available area (for the miniature preview). */
    float[] windowFraction() {
        int aw = Math.max(1, availableWidth()), ah = Math.max(1, availableHeight());
        int[] s = windowSize(percent);
        return new float[]{Math.min(1f, s[0] / (float) aw), Math.min(1f, s[1] / (float) ah)};
    }

    void openPositionPanel() {
        cancelInput();
        menu.hide();
        positionPanel.show();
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
        if (hotspotHandle(event)) return;
        route(event);
    }

    private void route(MotionEvent event) {
        try {
            if (router != null && router.handlePointer(event)) return;
        } catch (RuntimeException e) {
            Diag.err("router pointer", e);
        }
        forward(event);
    }

    // ---- invisible corner hotspot (only presses that start inside the corner are buffered) ----

    private float[] hotspotRect() {
        float size = Shortcuts.sizeDp * density();
        return HotspotGesture.rect(Shortcuts.corner, size, stage.getPaddingLeft(), stage.getPaddingTop(),
                stage.getWidth() - stage.getPaddingRight(), stage.getHeight() - stage.getPaddingBottom());
    }

    private boolean hotspotHandle(MotionEvent e) {
        int a = e.getActionMasked();
        float sx = e.getX() + surfaceView.getLeft(), sy = e.getY() + surfaceView.getTop();
        if (hotspot.state == HotspotGesture.IDLE) {
            if (!Shortcuts.hotspotOn || a != MotionEvent.ACTION_DOWN || e.getPointerCount() != 1 || anyMenu()) return false;
            int b = e.getButtonState();
            boolean primary = b == 0 || ((b & MotionEvent.BUTTON_PRIMARY) != 0
                    && (b & (MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_TERTIARY)) == 0);
            if (!primary || !hotspot.down(sx, sy, hotspotRect(), 12 * density())) return false;
            hotBuf.add(MotionEvent.obtain(e));
            handler.postDelayed(hotTimer, Shortcuts.holdMs);
            Diag.add("HOT  press inside corner, watching");
            return true;
        }
        if (a == MotionEvent.ACTION_DOWN) { // stale state from a lost gesture
            cancelHotspot();
            return hotspotHandle(e);
        }
        switch (a) {
            case MotionEvent.ACTION_MOVE: {
                int res = hotspot.move(sx, sy);
                if (res == HotspotGesture.SWALLOW) return true;
                if (res == HotspotGesture.REPLAY) {
                    Diag.add("HOT  cancelled: pointer moved, replaying press");
                    replayHot(e);
                    return true;
                }
                return buffer(e);
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                handler.removeCallbacks(hotTimer);
                int res = hotspot.up();
                if (a == MotionEvent.ACTION_CANCEL || res != HotspotGesture.REPLAY) {
                    recycleHot();
                    return true; // fired (or cancelled): the rest of the press is swallowed
                }
                Diag.add("HOT  short click, replaying press");
                replayHot(e);
                return true;
            }
            default:
                if (hotspot.state == HotspotGesture.CONSUMED) return true;
                return buffer(e);
        }
    }

    private boolean buffer(MotionEvent e) {
        if (hotBuf.size() >= 24) {
            handler.removeCallbacks(hotTimer);
            hotspot.reset();
            replayHot(e);
            return true;
        }
        hotBuf.add(MotionEvent.obtain(e));
        return true;
    }

    private void replayHot(MotionEvent last) {
        handler.removeCallbacks(hotTimer);
        java.util.ArrayList<MotionEvent> copy = new java.util.ArrayList<>(hotBuf);
        hotBuf.clear();
        for (MotionEvent b : copy) {
            route(b);
            b.recycle();
        }
        route(last);
    }

    private void recycleHot() {
        for (MotionEvent b : hotBuf) b.recycle();
        hotBuf.clear();
    }

    private void cancelHotspot() {
        handler.removeCallbacks(hotTimer);
        recycleHot();
        hotspot.reset();
    }

    void cancelInput() {
        if (router != null) router.cancelAll();
        cancelHotspot();
    }

    /** Briefly outlines the hotspot (only while settings are open); removed automatically. */
    void previewHotspot() {
        shortcutPanel.hideNow();
        clearPreview();
        float[] rc = hotspotRect();
        View v = new View(this);
        v.setBackground(Ui.shape(this, 10, 0x667DB7FF, Ui.ACCENT, 2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(rc[2] - rc[0]), Math.round(rc[3] - rc[1]));
        lp.leftMargin = Math.round(rc[0]);
        lp.topMargin = Math.round(rc[1]);
        stage.addView(v, lp);
        hotPreview = v;
        handler.removeCallbacks(removePreview);
        handler.postDelayed(removePreview, 3000);
    }

    private void clearPreview() {
        if (hotPreview != null) {
            stage.removeView(hotPreview);
            hotPreview = null;
        }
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

    /** Assigned mouse button toggles the panel; handled before any view sees the event. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (mouseShortcut(ev)) return true;
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (mouseShortcut(ev)) return true;
        return super.dispatchGenericMotionEvent(ev);
    }

    private boolean mouseShortcut(MotionEvent ev) {
        if (!Shortcuts.mouseAssigned() || ShortcutLearn.active()) return false;
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            int b = ev.getButtonState();
            if ((b & Shortcuts.mouseMask) != 0 && (b & MotionEvent.BUTTON_PRIMARY) == 0) {
                scMouse = true;
                shortcutToggle("assigned mouse button");
                return true;
            }
            scMouse = false;
            return false;
        }
        if (scMouse) {
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) scMouse = false;
            return true;
        }
        return false;
    }

    private void shortcutToggle(String source) {
        long now = SystemClock.uptimeMillis();
        if (now - lastShortcutAt < 250) {
            Diag.add("SC   duplicate shortcut suppressed (" + source + ")");
            return;
        }
        lastShortcutAt = now;
        toggleMenus(source);
    }

    /**
     * Keys. Order: learning session, assigned shortcut, Back, then hosted-app forwarding / D-pad translation.
     * Keys Android routes straight to the virtual display never reach this method.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (ShortcutLearn.onKey(event)) return true;
        if (Shortcuts.matchesKey(event)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                Diag.key("in ", event, -1, "-> assigned shortcut");
                shortcutToggle("assigned remote button");
            }
            return true; // holding or releasing never toggles again and is not forwarded
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) return backKey(event);
        boolean menuOpen = anyMenu();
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

    /** Plain Back: one Back per press, immediately. With a panel open it closes the panel instead. */
    private boolean backKey(KeyEvent e) {
        Diag.key("in ", e, -1, "back");
        lastBackKeyAt = SystemClock.uptimeMillis();
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            if (anyMenu()) backFromMenu(); else sendBack();
        }
        return true; // repeats and release are consumed so Back never fires twice
    }

    private boolean anyMenu() {
        return menu.isShowing() || inputMenu.isShowing() || shortcutPanel.isShowing() || positionPanel.isShowing();
    }

    /** One level up: submenus return to the control panel, the control panel closes. */
    private void backFromMenu() {
        if (inputMenu.isShowing() || shortcutPanel.isShowing() || positionPanel.isShowing()) backToPanel(); else dismissMenus();
    }

    void backToPanel() {
        inputMenu.hide();
        shortcutPanel.hide();
        positionPanel.hide();
        menu.show();
    }

    void dismissMenus() {
        menu.hide();
        inputMenu.hide();
        shortcutPanel.hide();
        positionPanel.hide();
    }

    void toggleMenus(String source) {
        if (anyMenu()) {
            Diag.add("MENU close via " + source);
            dismissMenus();
        } else {
            showMenu(source);
        }
    }

    void showMenu(String source) {
        cancelInput();
        Diag.add("MENU open via " + source);
        logGeometry("menu open");
        menu.show();
    }

    void openInputMenu() {
        cancelInput();
        menu.hide();
        inputMenu.show();
    }

    void openShortcutPanel() {
        cancelInput();
        menu.hide();
        inputMenu.hide();
        positionPanel.hide();
        shortcutPanel.show();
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
    int ownFocusMode() { return prefs.getInt("ownFocusMode", Prefs.OWN_FOCUS_DEFAULT); }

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
        Toast.makeText(this, "Captured. Click inside the app; capturing again in 8 s. Export from Settings.",
                Toast.LENGTH_LONG).show();
        handler.postDelayed(new Runnable() {
            @Override public void run() { captureFocus("8 s later"); }
        }, 8000);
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
        if (anyMenu()) backFromMenu(); else sendBack();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        surfaceReady = true;
        syncDisplay();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        cancelInput();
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
        clearPreview();
        cancelInput();
        ShortcutLearn.cancel();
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
