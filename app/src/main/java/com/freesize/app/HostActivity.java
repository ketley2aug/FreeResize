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
public class HostActivity extends BaseActivity {
    static final String EXTRA_COMPONENT = "component";
    static final String EXTRA_NAMED_WORKSPACE = "namedWorkspace";
    private NamedWorkspaces.Snapshot pendingNamedWorkspace;
    private static final String TAG = "FreeSize";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private FrameLayout stage;
    private SurfaceView surfaceView;
    final MenuAnchor menuAnchor = new MenuAnchor();

    private void anchorWindow() {
        if (active == null) return;
        View v = active.view; // zero pivot, translated and scaled by paint()
        menuAnchor.window(v.getTranslationX(), v.getTranslationY(),
                active.box.w * v.getScaleX(), active.box.h * v.getScaleY(),
                availableWidth(), availableHeight());
    }

    private void anchorPress(float x, float y) {
        menuAnchor.point(x-stage.getPaddingLeft(), y-stage.getPaddingTop(),
                availableWidth(), availableHeight());
    }

    void anchorDialog(android.view.Window window) {
        int gap = Ui.dp(this, 14);
        window.setGravity(Gravity.TOP | Gravity.LEFT);
        int requestedWidth = window.getAttributes().width;
        int requestedHeight = window.getAttributes().height;
        View decor = window.getDecorView();
        Runnable place = () -> {
            int w = availableWidth(), h = availableHeight();
            if (w <= 0 || h <= 0) return;
            android.view.WindowManager.LayoutParams lp = window.getAttributes();
            int width = Math.max(1, Math.min(requestedWidth, w - 2*gap));
            int cap = Math.max(1, h - 2*gap);
            int height = requestedHeight > 0 ? Math.min(requestedHeight, cap)
                    : decor.getHeight() >= cap ? cap : requestedHeight;
            int x = stage.getPaddingLeft() + menuAnchor.left(w, width, gap);
            int y = stage.getPaddingTop() + menuAnchor.top(h, height > 0 ? height : decor.getHeight(), gap);
            if (lp.x == x && lp.y == y && lp.width == width && lp.height == height) return;
            lp.width = width;
            lp.height = height;
            lp.x = x;
            lp.y = y;
            window.setAttributes(lp);
        };
        place.run();
        View.OnLayoutChangeListener relayout = (v,l,t,r,b,ol,ot,or,ob) -> place.run();
        decor.addOnLayoutChangeListener(relayout);
        decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { stage.addOnLayoutChangeListener(relayout); }
            public void onViewDetachedFromWindow(View v) { stage.removeOnLayoutChangeListener(relayout); }
        });
    }

    private ControlPanel menu;
    private WorkspaceDock workspaceDock;
    private Tips tips;
    private ShortcutPanel shortcutPanel;
    private PositionPanel positionPanel;
    private CustomRatioPanel ratioPanel;
    private ScalingPanel scalingPanel;
    private PresetPanel presetPanel;
    private Slot chromeHover, chromeTouch, chromePopup, chromeDrag;
    private GeometrySnapshot dragBefore, undoBefore, undoAfter;
    private Slot undoSlot;
    private float dragStartX, dragStartY;
    private boolean chromeMoved;
    private final int[] chromeLocation = new int[2];
    private final Runnable hideChrome = () -> {chromeHover=null; refreshWindowChrome();};
    private static final int REPLACE_WINDOW = 142;
    private String pendingReplacement;
    private float posX = Position.CENTER, posY = Position.CENTER;
    private String lastInsets = "";
    private String appLabel;
    private Drawable appIcon;
    private SharedPreferences prefs;
    private String component;

    private IResizeService service;
    private Shizuku.UserServiceArgs serviceArgs;

    private boolean displayCreated;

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
                openAnchoredMenu("corner hotspot");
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
    private int dmode = Density.AUTO;
    private int dval = Density.DEFAULT_PCT;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            factory=IResizeService.Stub.asInterface(binder);
            Diag.add("HOST shell connected");
            for(Slot slot:slots)slot.sync();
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
        if(state!=null)pendingReplacement=state.getString("pendingReplacement");
        Diag.restoreCrash(this);
        Diag.installCrashHandler(this);

        stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.BLACK);
        tips = new Tips(this, stage);

        mode=prefs.getInt("ws.mode",Workspace.AUTOMATIC);
        borderMode=prefs.getInt("ws.borders",WindowPlacement.ALWAYS);
        bars=new Bars();
        stage.addView(bars,new FrameLayout.LayoutParams(-1,-1));
        stage.setMotionEventSplittingEnabled(false);
        stage.setOnTouchListener(this::background);
        String first=component;
        int x=prefs.getInt("ws.x",0),y=prefs.getInt("ws.y",0);
        boolean namedRestored=false;
        // Configuration recreation follows the normal last-workspace path, rather than
        // reapplying an older named snapshot after the user has already made changes.
        if(state==null){
            java.util.List<NamedWorkspaces.Snapshot> saved=NamedWorkspaces.parse(
                    getIntent().getStringExtra(EXTRA_NAMED_WORKSPACE));
            if(!saved.isEmpty()) namedRestored=restoreNamedWorkspace(saved.get(0));
        }
        if(!namedRestored){
            if(getIntent().getBooleanExtra("restore",false) || state!=null){
                for(String saved:AppLists.parse(Prefs.safeString(prefs,"ws.ids"))){
                    if(slots.size()==3)break;
                    ComponentName cn=ComponentName.unflattenFromString(saved);
                    try{if(cn!=null && getPackageManager().getActivityInfo(cn,0).exported)add(saved);}
                    catch(Exception e){Diag.err("restore",e);}
                }
            }
            boolean restoring=!slots.isEmpty();
            add(first);
            if(restoring){canvas.panX=x;canvas.panY=y;Diag.add("Restoring workspace");}
        }

        // Place below the existing full-screen menu overlays, above hosted app surfaces.
        workspaceDock = new WorkspaceDock(stage, new WorkspaceDock.Actions() {
            public void addApp() { library(); }
            public void layout() { showLayoutChoices(); }
            public void fit() { toggleFitAll(); }
            public void overview() { showWorkspaceOverview(); }
            public void savedWorkspaces() { openSavedWorkspaces(); }
            public void closeAll() { confirmCloseAll(); }
            public void anchorDock() {
                menuAnchor.point(availableWidth()/2f, availableHeight(), availableWidth(), availableHeight());
            }
            public void settings() { cancelInput(); workspace(); }
            public void globalSettings() { cancelInput(); startActivity(new Intent(HostActivity.this, SettingsActivity.class)); }
            public void home() { cancelInput(); goHome(); }
            public boolean fitted() { return fit; }
            public boolean hoverEnabled() { return prefs.getBoolean("ws.dockHover",true); }
        });
        menu = new ControlPanel(this);
        stage.addView(menu.view, new FrameLayout.LayoutParams(-1, -1));
        inputMenu = new InputMenu(this);
        stage.addView(inputMenu.view, new FrameLayout.LayoutParams(-1, -1));
        shortcutPanel = new ShortcutPanel(this);
        stage.addView(shortcutPanel.view, new FrameLayout.LayoutParams(-1, -1));
        positionPanel = new PositionPanel(this);
        stage.addView(positionPanel.view, new FrameLayout.LayoutParams(-1, -1));
        ratioPanel = new CustomRatioPanel(this);
        stage.addView(ratioPanel.view, new FrameLayout.LayoutParams(-1, -1));
        scalingPanel = new ScalingPanel(this);
        stage.addView(scalingPanel.view, new FrameLayout.LayoutParams(-1, -1));
        presetPanel = new PresetPanel(this);
        stage.addView(presetPanel.view, new FrameLayout.LayoutParams(-1, -1));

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
        watch=new DisplayWatch(this,()->stage.post(this::applySize));
        Diag.add("HOST start Shizuku permission="+Shizuku.checkSelfPermission());
        applyBars();

        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
                    @Override public void onBackInvoked() { handleBack(); }
                });

        serviceArgs = new Shizuku.UserServiceArgs(
                new ComponentName(getPackageName(), ResizeService.class.getName()))
                .daemon(false)
                .processNameSuffix("resize")
                .version(4);
        try {
            Shizuku.bindUserService(serviceArgs, connection);
        } catch (RuntimeException e) {
            fail("Shizuku is not ready: " + e.getMessage());
            return;
        }
        // Contextual tips begin only after a hosted app is successfully launched.
    }

    /** Host keeps the validated v1.3 hide-bars behaviour when Immersive Mode is off. */
    @Override protected boolean legacyHide() { return true; }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Diag.add("HOST window focus=" + hasFocus);
        if (!hasFocus) {
            if (workspaceDock != null) workspaceDock.hide();
            stopPan();
            cancelInput();
            cancelChromeDrag();
            if(chromePopup==null)clearChromeHover();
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
    int densityMode() { return dmode; }
    int densityValue() { return dval; }
    int displayDpi() { return getResources().getConfiguration().densityDpi; }

    /** Applies a size/ratio change, warning first if it would leave no black area and no backup shortcut. */
    void requestWindow(final int rw, final int rh, final int pct) {
        guarded(rw, rh, pct, new Runnable() { @Override public void run() { setWindow(rw, rh, pct); } });
    }

    /** Runs commit now, or after the "no black area" confirmation when the new geometry would hide every way back. */
    void guarded(int rw, int rh, int pct, final Runnable commit) {
        int aw = availableWidth(), ah = availableHeight(), min = Ui.dp(this, 24);
        int[] now = windowSize(percent);
        int[] next = Sizing.window(aw, ah, rw, rh, pct);
        boolean hadBlack = Sizing.hasBlackArea(aw, ah, now[0], now[1], min);
        boolean willHave = Sizing.hasBlackArea(aw, ah, next[0], next[1], min);
        if (!hadBlack || willHave || Shortcuts.anyEnabled()) {
            commit.run();
            refreshPanels();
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
                            commit.run();
                            refreshPanels();
                        } },
                        new Runnable() { @Override public void run() { refreshPanels(); openShortcutPanel(); } },
                        new Runnable() { @Override public void run() { commit.run(); refreshPanels(); } },
                        new Runnable() { @Override public void run() { refreshPanels(); } }},
                -1);
    }

    void refreshPanels() {
        menu.refresh();
        if (ratioPanel.isShowing()) ratioPanel.refresh();
        if (scalingPanel.isShowing()) scalingPanel.refresh();
        if (presetPanel.isShowing()) presetPanel.refresh();
    }

    String appLabel() { return appLabel; }
    Drawable appIcon() { return appIcon; }
    float displayAspect() { return availableHeight() > 0 ? (float) availableWidth() / availableHeight() : 1.78f; }

    void setWindow(int newRatioW, int newRatioH, int newPercent) {
        ratioW = newRatioW;
        ratioH = newRatioH;
        percent = newPercent;
        prefs.edit()
                .putInt(component + "/w", ratioW)
                .putInt(component + "/h", ratioH)
                .putInt(component + "/percent", percent)
                .apply();
        applySize();
        logGeometry("window changed");

    }

    /** Density mode change: never touches window size or position. Also keeps the v1.4 /scale boolean for downgrades. */
    void setDensity(int mode, int value) {
        dmode = Density.validMode(mode);
        dval = Density.clampPct(value);
        prefs.edit()
                .putInt(component + "/dmode", dmode)
                .putInt(component + "/dval", dval)
                .putBoolean(component + "/scale", dmode != Density.ORIGINAL)
                .apply();
        applySize();
    }

    /** Applies a saved preset: size, ratio, position and scaling in one step, with one virtual-display resize. */
    void applyPreset(final Presets.Preset pr) {
        final Presets.Preset p = pr.copy(pr.name);
        guarded(p.rw, p.rh, p.pct, new Runnable() {
            @Override public void run() {
                ratioW = p.rw; ratioH = p.rh; percent = p.pct;
                posX = Position.clamp01(p.px); posY = Position.clamp01(p.py);
                dmode = Density.validMode(p.dmode); dval = Density.clampPct(p.dval);
                prefs.edit()
                        .putInt(component + "/w", ratioW).putInt(component + "/h", ratioH).putInt(component + "/percent", percent)
                        .putFloat(component + "/px", posX).putFloat(component + "/py", posY)
                        .putInt(component + "/dmode", dmode).putInt(component + "/dval", dval)
                        .putBoolean(component + "/scale", dmode != Density.ORIGINAL)
                        .apply();
                applySize();
                logGeometry("preset applied");
                Diag.add("PRESET applied " + p.pct + "% " + p.rw + ":" + p.rh + " pos=" + posX + "," + posY + " " + Density.modeName(dmode));

            }
        });
    }

    Presets.Preset currentAsPreset(String name) {
        return Presets.make(name, percent, ratioW, ratioH, posX, posY, dmode, dval);
    }

    java.util.List<Presets.Preset> presets() {
        int[] bad = {0};
        java.util.List<Presets.Preset> l = Presets.parse(Prefs.safeString(prefs, component + "/presets"), bad);
        if (bad[0] > 0) Diag.add("PREF invalid presets skipped: " + bad[0]);
        return l;
    }

    void savePresets(java.util.List<Presets.Preset> l) {
        prefs.edit().putString(component + "/presets", Presets.serialize(l)).apply();
    }

    java.util.List<Ratios.Entry> savedRatios() {
        int[] bad = {0};
        java.util.List<Ratios.Entry> l = Ratios.parse(Prefs.safeString(prefs, "g.ratios"), bad);
        if (bad[0] > 0) Diag.add("PREF invalid custom ratios skipped: " + bad[0]);
        return l;
    }

    void saveRatios(java.util.List<Ratios.Entry> l) {
        prefs.edit().putString("g.ratios", Ratios.serialize(l)).apply();
    }

    void applyCustomRatio(int w, int h) {
        Diag.add("RATIO custom applied " + w + ":" + h);
        requestWindow(w, h, percent);
    }

    void resetInput() {
        cfg.reset();
        cfg.profile = Prefs.defProfile(prefs);
        cfg.dpad = Prefs.defDpad(prefs);
        inputChanged();
    }

    /**
     * Resizes AND positions the on-screen view; surfaceChanged then resizes the virtual display. Touch coordinates
     * reach us relative to this view, so a different origin never changes what the hosted app receives.
     */
    private DisplayWatch watch;
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        Diag.add("MEMORY pressure="+level+" sessions="+slots.size());
    }
    private IResizeService factory;
    private final java.util.ArrayList<Slot> slots=new java.util.ArrayList<>();
    private Slot active;
    private final Workspace canvas=new Workspace();
    private boolean fit, editing;
    private Slot maximized;
    private int mode;
    private final class Slot implements SurfaceHolder.Callback {
        final String id;
        final SurfaceView view=new SurfaceView(HostActivity.this);
        final WindowToolbar toolbar;
        final Workspace.Box box=new Workspace.Box(1,1);
        IResizeService endpoint;
        int dpi, display=-1;
        boolean created,ready;
        volatile boolean closed;

        Slot(String id){
            this.id=id;
            Prefs.initializeApp(prefs,id);
            box.x=prefs.getInt(id+"/canvasX",slots.size()*availableWidth());
            box.y=prefs.getInt(id+"/canvasY",0);
            view.setPivotX(0);view.setPivotY(0);
            view.getHolder().addCallback(this);
            view.setOnTouchListener((v,e)->{
                if(editing)return move(this,e);
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN) select(this);
                if(active==this)pointer(e);
                return true;
            });
            view.setOnGenericMotionListener((v,e)->{
                if(editing || (e.getSource() & InputDevice.SOURCE_CLASS_POINTER)==0)return false;
                if(e.getActionMasked()==MotionEvent.ACTION_SCROLL)select(this);
                if(active==this)pointer(e);
                else if(display>=0 && Prefs.safeInt(prefs,id+"/in.profile",InputConfig.TOUCH)!=InputConfig.TOUCH)
                    forward(e,endpoint);
                return true;
            });
            toolbar=new WindowToolbar(HostActivity.this,new WindowToolbar.Listener(){
                public void action(int action){toolbarAction(Slot.this,action);}
                public boolean move(MotionEvent event){return dragFromToolbar(Slot.this,event);}
                public void popupVisibility(boolean open){
                    if(open)chromePopup=Slot.this;
                    else if(chromePopup==Slot.this){chromePopup=null;scheduleChromeHide();}
                    refreshWindowChrome();
                }
            });
        }

        void sync(){
            if(closed || !ready || factory==null || isFinishing())return;
            SurfaceHolder holder=view.getHolder();
            int w=box.w,h=box.h,d=dpi;
            if(w<2 || h<2 || holder.getSurfaceFrame().width()!=w || holder.getSurfaceFrame().height()!=h)return;
            try {
                if(endpoint==null){
                    endpoint=IResizeService.Stub.asInterface(factory.openSession());
                    endpoint.setDiag(Diag.enabled);
                }
            }catch(Exception e){failed(e.toString());return;}
            boolean first=!created, focus=ownFocus();
            created=true;
            if(active==this)service=endpoint;
            worker.execute(()->{
                if(closed)return;
                try{
                    if(first){
                        int result=endpoint.createDisplay(holder.getSurface(),w,h,d,focus);
                        if(closed)return;
                        String error=endpoint.launch(id,false);
                        handler.post(()->{
                            if(closed)return;
                            if(error!=null){failed(error);return;}
                            display=result;
                            if(active==this){displayCreated=true;targetDisplay=result;}
                            recordRecent(id);
                            Diag.add("SESSION ready display="+display);
                            if (!anyMenu() && tips != null) tips.showForWindowCount(slots.size());
                        });
                    }else{
                        endpoint.resizeDisplay(w,h,d);
                        endpoint.setSurface(holder.getSurface());
                    }
                }catch(Exception e){handler.post(()->failed(e.toString()));}
            });
        }
        void failed(String error){
            if(closed)return;
            Diag.add("SESSION failure "+error);
            Toast.makeText(HostActivity.this,"Unable to host app. Check diagnostics.",Toast.LENGTH_LONG).show();
            close(this);
        }
        public void surfaceCreated(SurfaceHolder holder){Diag.add("Surface created");}
        public void surfaceChanged(SurfaceHolder holder,int f,int w,int h){ready=true;sync();}
        public void surfaceDestroyed(SurfaceHolder holder){
            ready=false;
            if(active==this)cancelInput();
            if(!closed && endpoint!=null)worker.execute(()->{
                try{endpoint.setSurface(null);}catch(RemoteException e){Diag.err("detach",e);}
            });
        }
        void dispose(){
            closed=true;
            view.getHolder().removeCallback(this);
            stage.removeView(view);
            stage.removeView(toolbar);
            if(chromeHover==this)chromeHover=null;
            if(chromeTouch==this)chromeTouch=null;
            if(chromePopup==this)chromePopup=null;
            if(chromeDrag==this){chromeDrag=null;dragBefore=null;moving=null;}
            if(endpoint!=null)worker.execute(()->{
                try{endpoint.releaseDisplay();}catch(RemoteException e){Diag.err("release",e);}
            });
        }
    }

    private void select(Slot s){
        if(active==s)return;
        if(active!=null)cancelInput();
        if(menu!=null)menu.cancelPending();
        if(scalingPanel!=null)scalingPanel.cancelPending();
        active=s;
        component=s.id;
        service=s.endpoint;
        surfaceView=s.view;
        targetDisplay=s.display;
        displayCreated=s.display>=0;
        appIcon=null;
        cfg.reset();
        loadProfile();
        Diag.add("FOCUS "+targetDisplay);
        refreshWindowChrome();
    }

    private void add(String id){
        ComponentName cn=ComponentName.unflattenFromString(id);
        if(cn==null || cn.getPackageName().equals(getPackageName()) || AppLists.isFreeSizePackage(cn.getPackageName()))return;
        for(Slot s:slots)if(ComponentName.unflattenFromString(s.id).getPackageName().equals(cn.getPackageName())){
            select(s);snap();return;
        }
        if(slots.size()==3){
            WorkspaceDialog.show(this,"Replace an app",names(),-1,i->{close(slots.get(i));add(id);});
            return;
        }
        Slot s=new Slot(id);
        slots.add(s);
        select(s);
        attachSlot(s);
        applySize();
        snap();
    }
    private void attachSlot(Slot s){
        stage.addView(s.view,0,new FrameLayout.LayoutParams(1,1,Gravity.TOP|Gravity.LEFT));
        // Overlay is above hosted surfaces, but below every modal panel.
        stage.addView(s.toolbar,stage.indexOfChild(bars)+1,
                new FrameLayout.LayoutParams(s.toolbar.normalWidth(),s.toolbar.toolbarHeight(),Gravity.TOP|Gravity.LEFT));
    }

    /** Opens the named-workspace list from the existing menu or future dock. */
    void openSavedWorkspaces(){
        stopPan();
        cancelInput();
        dismissMenus();
        SavedWorkspacePanel.show(this,this::captureNamedWorkspace,this::restoreNamedWorkspace);
    }

    private NamedWorkspaces.Snapshot captureNamedWorkspace(String name){
        int w=availableWidth(),h=availableHeight();
        if(slots.isEmpty() || w<=0 || h<=0)return null;
        java.util.List<NamedWorkspaces.Window> windows=new java.util.ArrayList<>();
        for(Slot slot:slots){
            String id=slot.id;
            int[] def=Prefs.defRatio(prefs);
            int rw=slot==active?ratioW:Prefs.safeInt(prefs,id+"/w",def[0]);
            int rh=slot==active?ratioH:Prefs.safeInt(prefs,id+"/h",def[1]);
            if(!(rw==0 && rh==0) && Ratios.validate(rw,rh)!=null){rw=def[0];rh=def[1];}
            int pct=slot==active?percent:Prefs.safeInt(prefs,id+"/percent",Prefs.defPercent(prefs));
            float px=slots.size()==1 && mode!=Workspace.FREEFORM?posX:Prefs.getPos(prefs,id,true);
            float py=slots.size()==1 && mode!=Workspace.FREEFORM?posY:Prefs.getPos(prefs,id,false);
            windows.add(new NamedWorkspaces.Window(id,pct,rw,rh,px,py,
                    NamedWorkspaces.offsetFraction(slot.box.x,w),NamedWorkspaces.offsetFraction(slot.box.y,h)));
        }
        return new NamedWorkspaces.Snapshot(name,component,mode,prefs.getInt("ws.gap",16),
                prefs.getInt("ws.margin",16),NamedWorkspaces.panFraction(canvas.panX,canvas.width,w),
                NamedWorkspaces.panFraction(canvas.panY,canvas.height,h),w/(float)h,
                prefs.getBoolean("ws.center",true),fit,windows);
    }

    /** Reuses matching live sessions, releases removed apps, and applies all geometry together.
     * The saved snapshot itself is never mutated, and missing apps remain listed for future use. */
    private boolean restoreNamedWorkspace(NamedWorkspaces.Snapshot snapshot){
        java.util.List<NamedWorkspaces.Window> available=new java.util.ArrayList<>();
        for(NamedWorkspaces.Window window:snapshot.windows)
            if(SavedWorkspacePanel.available(this,window.id))available.add(window);
        if(available.isEmpty()){
            Toast.makeText(this,"No saved apps are available to restore.",Toast.LENGTH_SHORT).show();
            return false;
        }
        stopPan();
        cancelChromeDrag();clearChromeHover();
        undoBefore=undoAfter=null;undoSlot=null;
        if(workspaceDock!=null)workspaceDock.hide();
        cancelInput();
        if(menu!=null){menu.cancelPending();dismissMenus();}
        if(scalingPanel!=null)scalingPanel.cancelPending();
        java.util.Map<String,Slot> keep=new java.util.HashMap<>();
        for(Slot slot:slots){
            boolean retained=false;
            for(NamedWorkspaces.Window window:available)if(window.id.equals(slot.id)){retained=true;break;}
            if(retained)keep.put(slot.id,slot);else slot.dispose();
        }
        slots.clear();
        active=null;service=null;targetDisplay=-1;displayCreated=false;moving=null;
        editing=false;fit=snapshot.fit;maximized=null;mode=snapshot.mode;

        // Only workspace geometry is intentionally restored. Mouse settings, scaling,
        // favourites, recents, global defaults and per-app named presets are not touched.
        SharedPreferences.Editor e=prefs.edit().putInt("ws.gap",snapshot.gap).putInt("ws.margin",snapshot.margin)
                .putBoolean("ws.center",snapshot.center);
        for(NamedWorkspaces.Window window:available){
            String k=window.id+"/";
            Prefs.initializeApp(prefs,window.id);
            e.putInt(k+"w",window.rw).putInt(k+"h",window.rh).putInt(k+"percent",window.pct)
                    .putFloat(k+"px",window.px).putFloat(k+"py",window.py);
        }
        e.apply();
        Slot selected=null;
        for(NamedWorkspaces.Window window:available){
            Slot slot=keep.get(window.id);
            if(slot==null){
                slot=new Slot(window.id);
                attachSlot(slot);
            }
            slots.add(slot);
            if(window.id.equals(snapshot.selected))selected=slot;
        }
        select(selected==null?slots.get(0):selected);
        // Apply normalized coordinates only when measured stage bounds are available.
        pendingNamedWorkspace=snapshot;
        applySize();
        if(menu!=null)menu.refresh();
        if(available.size()<snapshot.windows.size())
            Toast.makeText(this,"Restored available apps. "+(snapshot.windows.size()-available.size())+" unavailable.",Toast.LENGTH_LONG).show();
        else Toast.makeText(this,"Workspace restored",Toast.LENGTH_SHORT).show();
        return true;
    }

    private void close(Slot s){
        if(!slots.remove(s))return;
        if(menu!=null)menu.cancelPending();
        if(scalingPanel!=null)scalingPanel.cancelPending();
        if(active==s)cancelInput();
        s.dispose();
        maximized=null;
        if(slots.isEmpty()){save();finish();return;}
        if(active==s)select(slots.get(0));
        applySize();
        snap();
    }
    void closeSelected(){dismissMenus();close(active);}
    void library(){
        dismissMenus();
        startActivityForResult(new Intent(this,MainActivity.class).putExtra("pick",true),42);
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==42 && result==RESULT_OK && data!=null)add(data.getStringExtra(EXTRA_COMPONENT));
        if(code==REPLACE_WINDOW){
            String previous=pendingReplacement;
            pendingReplacement=null;
            if(result==RESULT_OK && data!=null)replaceSlot(previous,data.getStringExtra(EXTRA_COMPONENT));
        }
    }

    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(pendingReplacement!=null)state.putString("pendingReplacement",pendingReplacement);
    }

    private void chooseReplacement(Slot slot){
        if(!slots.contains(slot))return;
        dismissMenus();
        pendingReplacement=slot.id;
        startActivityForResult(new Intent(this,MainActivity.class).putExtra("pick",true),REPLACE_WINDOW);
    }

    private void replaceSlot(String previous,String id){
        if(previous==null || id==null)return;
        ComponentName cn=ComponentName.unflattenFromString(id);
        if(cn==null || cn.getPackageName().equals(getPackageName()) || AppLists.isFreeSizePackage(cn.getPackageName()))return;
        try{if(!getPackageManager().getActivityInfo(cn,0).exported)return;}
        catch(android.content.pm.PackageManager.NameNotFoundException e){
            report("This app is no longer installed.");return;
        }
        Slot target=null;
        for(Slot slot:slots){
            if(slot.id.equals(previous))target=slot;
            ComponentName running=ComponentName.unflattenFromString(slot.id);
            if(running!=null && running.getPackageName().equals(cn.getPackageName())){
                select(slot);snap();return; // no duplicate virtual displays
            }
        }
        if(target==null){report("This window is no longer open.");return;}
        int index=slots.indexOf(target);
        Slot next=new Slot(id);
        next.box.x=target.box.x;next.box.y=target.box.y;
        if(active==target)cancelInput();
        slots.set(index,next);
        target.dispose(); // worker releases old display before opening this slot's new one
        maximized=null;fit=false;editing=false;
        select(next);
        attachSlot(next);
        applySize();snap();
    }
    private String[] names(){
        String[] names=new String[slots.size()];
        for(int i=0;i<names.length;i++){
            Slot s=slots.get(i);
            String label=s.id.split("/")[0];
            try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(label,0)).toString();}
            catch(Exception ignored){}
            names[i]=(s==active?"●  ":"○  ")+label;
        }
        return names;
    }
    private void loadProfile(){
        Prefs.initializeApp(prefs, component);
        // Apps without stored settings follow the configurable defaults (factory: 75% / 16:9 / Center / Automatic)
        int[] defRatio = Prefs.defRatio(prefs);
        ratioW = Prefs.safeInt(prefs, component + "/w", defRatio[0]);
        ratioH = Prefs.safeInt(prefs, component + "/h", defRatio[1]);
        if (!(ratioW == 0 && ratioH == 0) && Ratios.validate(ratioW, ratioH) != null) { ratioW = defRatio[0]; ratioH = defRatio[1]; }
        percent = Math.max(Sizing.MIN_PERCENT, Math.min(Sizing.MAX_PERCENT, Prefs.safeInt(prefs, component + "/percent", Prefs.defPercent(prefs))));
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
        dmode = Prefs.appDMode(prefs, component);
        dval = Prefs.appDVal(prefs, component);
        cfg.load(prefs, component);
        // a never-configured app starts from the default input profile / D-pad mode (InputConfig itself is unchanged)
        if (!prefs.contains(component + "/in.profile")) cfg.profile = Prefs.defProfile(prefs);
        if (!prefs.contains(component + "/in.dpad")) cfg.dpad = Prefs.defDpad(prefs);
        router = new InputRouter(this);
    }
    private int gap(){return Ui.dp(this,prefs.getInt("ws.gap",16));}
    private void applySize(){
        int w=availableWidth(),h=availableHeight();
        if(w<=0 || h<=0 || slots.isEmpty() || isDestroyed() || isFinishing())return;
        if(chromeDrag!=null)cancelChromeDrag();
        Workspace.Box[] boxes=new Workspace.Box[slots.size()];
        for(int i=0;i<boxes.length;i++){
            Slot s=slots.get(i);
            boxes[i]=s.box;
            int[] def=Prefs.defRatio(prefs);
            int p=s==active?percent:Prefs.safeInt(prefs,s.id+"/percent",Prefs.defPercent(prefs));
            int[] size=s==active?windowSize(p):Sizing.window(w,h,
                    Prefs.safeInt(prefs,s.id+"/w",def[0]),Prefs.safeInt(prefs,s.id+"/h",def[1]),p);
            s.box.w=size[0];s.box.h=size[1];
            int next=Density.dpi(getResources().getConfiguration().densityDpi,p,
                    s==active?dmode:Prefs.appDMode(prefs,s.id),s==active?dval:Prefs.appDVal(prefs,s.id));
            FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)s.view.getLayoutParams();
            boolean changed=s.dpi!=next;
            s.dpi=next;
            if(lp.width!=size[0] || lp.height!=size[1]){
                if(s==active)cancelInput();
                lp.width=size[0];lp.height=size[1];s.view.setLayoutParams(lp);
            }else if(changed)s.sync();
        }
        NamedWorkspaces.Snapshot pending=pendingNamedWorkspace;
        if(pending!=null && mode==Workspace.FREEFORM){
            for(Slot slot:slots){
                NamedWorkspaces.Window window=pending.window(slot.id);
                if(window!=null){slot.box.x=window.xAt(w);slot.box.y=window.yAt(h);}
            }
        }
        canvas.layout(boxes,w,h,gap(),Ui.dp(this,prefs.getInt("ws.margin",16)),mode,prefs.getBoolean("ws.center",true));
        if(boxes.length==1 && mode!=Workspace.FREEFORM){
            int[] o=Position.origin(w,h,boxes[0].w,boxes[0].h,posX,posY);
            boxes[0].x=o[0];boxes[0].y=o[1];
            canvas.width=w;canvas.height=h;canvas.panX=canvas.panY=0;
        }
        if(pending!=null){
            canvas.pan(NamedWorkspaces.restorePan(pending.panX,canvas.width,w),
                    NamedWorkspaces.restorePan(pending.panY,canvas.height,h),w,h);
            pendingNamedWorkspace=null;
        }
        Diag.add("LAYOUT mode="+mode+" viewport="+w+"x"+h+" canvas="+canvas.width+"x"+canvas.height);
        paint();
        save();
    }
    private void paint(){
        int w=availableWidth(),h=availableHeight();
        if(w<=0 || h<=0 || canvas.width==0)return;
        for(Slot s:slots){
            Workspace.Box b=s.box;
            float scale=fit?canvas.fit(w,h):1;
            float x=fit?(w-canvas.width*scale)/2:-canvas.panX;
            float y=fit?(h-canvas.height*scale)/2:-canvas.panY;
            x+=b.x*scale;y+=b.y*scale;
            if(maximized!=null){
                if(s==maximized){
                    scale=Math.min((w-2f*Ui.dp(this,20))/b.w,(h-2f*Ui.dp(this,20))/b.h);
                    x=(w-b.w*scale)/2;y=(h-b.h*scale)/2;
                }else x=-b.w-100;
            }
            s.view.setScaleX(scale);s.view.setScaleY(scale);
            s.view.setTranslationX(x);s.view.setTranslationY(y);
            placeToolbar(s,x+stage.getPaddingLeft(),y+stage.getPaddingTop(),b.w*scale,b.h*scale);
        }
        refreshWindowChrome();
        bars.invalidate();
    }
    private void placeToolbar(Slot slot,float x,float y,float w,float h){
        WindowToolbar bar=slot.toolbar;
        if(bar.getParent()!=stage)return;
        bar.anchor=maximized!=null && slot!=maximized?null:WindowChromeGeometry.anchor(x,y,w,h,
                stage.getPaddingLeft(),stage.getPaddingTop(),stage.getWidth()-stage.getPaddingRight(),
                stage.getHeight()-stage.getPaddingBottom(),bar.normalWidth(),bar.compactWidth(),
                bar.toolbarHeight(),Ui.dp(this,3),Ui.dp(this,10));
        WindowChromeGeometry.Anchor a=bar.anchor;
        if(a==null)return;
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)bar.getLayoutParams();
        if(lp.width!=a.width || lp.height!=a.height){
            lp.width=a.width;lp.height=a.height;bar.setLayoutParams(lp);
        }
        bar.setTranslationX(a.x-stage.getPaddingLeft());
        bar.setTranslationY(a.y-stage.getPaddingTop());
    }

    private boolean chromeSuppressed(){
        return editing || (workspaceDock!=null && workspaceDock.keyboardOpen()) || presetPanel!=null && anyMenu();
    }

    void refreshWindowChrome(){
        if(prefs==null || stage==null)return;
        boolean suppress=chromeSuppressed();
        if(suppress && chromeDrag==null){
            handler.removeCallbacks(hideChrome);chromeHover=null;chromeTouch=null;
        }
        int preference=Prefs.safeInt(prefs,WindowChromeGeometry.PREF,WindowChromeGeometry.AUTO);
        for(Slot slot:slots){
            WindowToolbar bar=slot.toolbar;
            boolean visible=!suppress && bar.anchor!=null &&
                    WindowChromeGeometry.visible(preference,slot==active,
                            slot==chromeHover || slot==chromeTouch || slot==chromePopup,slot==chromeDrag);
            bar.setVisibility(visible?View.VISIBLE:View.GONE);
            if(visible)bar.update(slot==maximized,canUndoMove(slot),bar.anchor.width<bar.normalWidth());
        }
    }

    private void clearChromeHover(){
        handler.removeCallbacks(hideChrome);chromeHover=null;chromeTouch=null;
        refreshWindowChrome();
    }

    private void scheduleChromeHide(){
        if(chromeHover!=null && chromeTouch==null && chromePopup==null && chromeDrag==null
                && !handler.hasCallbacks(hideChrome))handler.postDelayed(hideChrome,650);
    }

    private Slot hoverTarget(float x,float y,boolean actualOnly){
        // Prefer a currently revealed toolbar over a neighboring window's reveal strip.
        for(Slot slot:slots)if(slot.toolbar.getVisibility()==View.VISIBLE
                && slot.toolbar.anchor!=null && slot.toolbar.anchor.contains(x,y))return slot;
        if(actualOnly)return null;
        if(chromeHover!=null && chromeHover.toolbar.anchor!=null
                && chromeHover.toolbar.anchor.trigger(x,y))return chromeHover;
        for(Slot slot:slots)if(slot.toolbar.anchor!=null && slot.toolbar.anchor.trigger(x,y))return slot;
        return null;
    }

    private void trackChromeHover(MotionEvent e){
        if(stage==null || chromeSuppressed() || (e.getSource()&InputDevice.SOURCE_CLASS_POINTER)==0)return;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_HOVER_EXIT){scheduleChromeHide();return;}
        if(action!=MotionEvent.ACTION_HOVER_ENTER && action!=MotionEvent.ACTION_HOVER_MOVE)return;
        stage.getLocationInWindow(chromeLocation);
        Slot candidate=hoverTarget(e.getX()-chromeLocation[0],e.getY()-chromeLocation[1],false);
        if(candidate==null){scheduleChromeHide();return;}
        handler.removeCallbacks(hideChrome);
        if(chromeHover!=candidate){chromeHover=candidate;refreshWindowChrome();}
    }

    private void trackChromeTouch(MotionEvent e){
        if(stage==null || chromeSuppressed())return;
        int a=e.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){
            stage.getLocationInWindow(chromeLocation);
            chromeTouch=hoverTarget(e.getX()-chromeLocation[0],e.getY()-chromeLocation[1],true);
            if(chromeTouch!=null)handler.removeCallbacks(hideChrome);
        }else if(a==MotionEvent.ACTION_UP || a==MotionEvent.ACTION_CANCEL){
            chromeTouch=null;scheduleChromeHide();refreshWindowChrome();
        }
    }

    void chooseToolbarMode(){
        dismissMenus();
        String[] options=WindowChromeGeometry.OPTIONS.clone();
        int current=WindowChromeGeometry.mode(Prefs.safeInt(prefs,WindowChromeGeometry.PREF,0));
        options[current]="●  "+options[current];
        WorkspaceDialog.show(this,"Window toolbar",options,-1,i->{
            prefs.edit().putInt(WindowChromeGeometry.PREF,i).apply();
            clearChromeHover();
        });
    }

    private void toolbarAction(Slot slot,int action){
        if(!slots.contains(slot) || slot.closed || chromeSuppressed())return;
        stopPan();
        select(slot);
        if(action==WindowToolbar.BACK){sendBack();return;}
        if(action==WindowToolbar.RESTART){restartApp();return;}
        if(action==WindowToolbar.CLOSE){close(slot);return;}
        if(action==WindowToolbar.REPLACE){chooseReplacement(slot);return;}
        if(action==WindowToolbar.MAXIMIZE){toggleMaximize();return;}
        if(action==WindowToolbar.MOVE){anchorWindow();openPositionPanel();return;}
        if(action==WindowToolbar.UNDO){undoMove(slot);return;}
        if(action==WindowToolbar.SETTINGS)showMenu("window toolbar");
    }

    /** Capture only geometry, not any application's data or preferences. */
    private final class GeometrySnapshot {
        final Slot[] order=slots.toArray(new Slot[0]);
        final int[] rects=new int[order.length*4];
        final int layout=mode, px=canvas.panX, py=canvas.panY;
        GeometrySnapshot(){
            for(int i=0;i<order.length;i++){
                Workspace.Box b=order[i].box;
                rects[i*4]=b.x;rects[i*4+1]=b.y;rects[i*4+2]=b.w;rects[i*4+3]=b.h;
            }
        }
        boolean sameOrder(){
            if(slots.size()!=order.length)return false;
            for(int i=0;i<order.length;i++)if(order[i]!=slots.get(i))return false;
            return true;
        }
        boolean matches(){
            if(layout!=mode || !sameOrder() || fit || maximized!=null)return false;
            for(int i=0;i<order.length;i++){
                Workspace.Box b=order[i].box;
                if(order[i]!=slots.get(i) || b.x!=rects[i*4] || b.y!=rects[i*4+1]
                        || b.w!=rects[i*4+2] || b.h!=rects[i*4+3])return false;
            }
            return true;
        }
        void restore(){
            mode=layout;
            for(int i=0;i<order.length;i++){
                order[i].box.x=rects[i*4];order[i].box.y=rects[i*4+1];
            }
            canvas.panX=px;canvas.panY=py;
        }
    }

    private boolean canUndoMove(Slot slot){
        return undoSlot==slot && undoAfter!=null && undoAfter.matches()
                && !prefs.getBoolean("ws.locked",false);
    }

    private void undoMove(Slot slot){
        if(!canUndoMove(slot))return;
        GeometrySnapshot old=undoBefore;
        undoBefore=undoAfter=null;undoSlot=null;
        old.restore();applySize();pan(old.px,old.py);save();
    }

    private void cancelChromeDrag(){
        if(chromeDrag==null)return;
        GeometrySnapshot before=dragBefore;
        chromeDrag=null;moving=null;dragBefore=null;
        if(before!=null && before.sameOrder()){before.restore();paint();}
    }

    private boolean dragFromToolbar(Slot slot,MotionEvent event){
        // The explicit move handle alone owns the drag; hosted-app gestures remain untouched.
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            if(fit || maximized!=null || prefs.getBoolean("ws.locked",false))return false;
            stopPan();select(slot);cancelInput();
            chromeDrag=slot;dragBefore=new GeometrySnapshot();chromeMoved=false;
            dragStartX=event.getRawX();dragStartY=event.getRawY();
            return true;
        }
        if(chromeDrag!=slot || dragBefore==null)return false;
        if(action==MotionEvent.ACTION_CANCEL){cancelChromeDrag();return true;}
        if(action==MotionEvent.ACTION_MOVE){
            float dx=event.getRawX()-dragStartX,dy=event.getRawY()-dragStartY;
            if(!chromeMoved && Math.hypot(dx,dy)<android.view.ViewConfiguration.get(this).getScaledTouchSlop())return true;
            chromeMoved=true;moving=slot;
            int i=slots.indexOf(slot)*4;
            Workspace.Box b=slot.box;
            b.x=Math.max(0,dragBefore.rects[i]+Math.round(dx));
            b.y=Math.max(0,dragBefore.rects[i+1]+Math.round(dy));
            if(prefs.getBoolean("ws.snap",true))for(Slot other:slots)if(other!=slot){
                Workspace.Box a=other.box;
                if(Math.abs(b.x-a.x)<gap())b.x=a.x;
                if(Math.abs(b.y-a.y)<gap())b.y=a.y;
            }
            paint();return true; // translation only, no virtual display recreation
        }
        if(action==MotionEvent.ACTION_UP){
            GeometrySnapshot before=dragBefore;
            chromeDrag=null;dragBefore=null;moving=null;
            if(!chromeMoved){toolbarAction(slot,WindowToolbar.MOVE);return true;}
            int x = slot.box.x, y = slot.box.y;
            if (mode != Workspace.FREEFORM) {
                before.restore();
                paint();
                anchorWindow();
                confirmMovement(false, () -> commitDrag(slot, before, x, y));
            } else commitDrag(slot, before, x, y);
            return true;
        }
        return true;
    }

    private void commitDrag(Slot slot, GeometrySnapshot before, int x, int y) {
        Workspace.Box[] boxes=new Workspace.Box[slots.size()];
        for(int i=0;i<boxes.length;i++)boxes[i]=slots.get(i).box;
        Workspace.Box b=slot.box;
        WindowPlacement.place(b,boxes,x,y,gap(),Ui.dp(this,prefs.getInt("ws.margin",16)));
        applySize();
        if(b.x+b.w<=canvas.panX || b.x>=canvas.panX+availableWidth()
                || b.y+b.h<=canvas.panY || b.y>=canvas.panY+availableHeight())snap();
        undoSlot=slot;undoBefore=before;undoAfter=new GeometrySnapshot();
        refreshWindowChrome();
        scheduleChromeHide();
    }

    private void snap(){
        fit=false;maximized=null;
        Workspace.Box b=active.box;
        pan(b.x+(b.w-availableWidth())/2,b.y+(b.h-availableHeight())/2);
    }
    private void pan(int x,int y){
        canvas.pan(x,y,availableWidth(),availableHeight());
        paint();bars.reveal();
    }
    private void save(){
        if(prefs==null)return;
        SharedPreferences.Editor e=prefs.edit().putInt("ws.mode",mode)
            .putInt("ws.x",canvas.panX).putInt("ws.y",canvas.panY);
        java.util.List<String> ids=new java.util.ArrayList<>();
        for(Slot s:slots){
            ids.add(s.id);
            if(mode==Workspace.FREEFORM)e.putInt(s.id+"/canvasX",s.box.x).putInt(s.id+"/canvasY",s.box.y);
        }
        e.putString("ws.selected",component);
        e.putString("ws.ids",AppLists.serialize(ids)).apply();
    }
    @Override protected void onPause(){
        if(workspaceDock!=null)workspaceDock.hide();
        stopPan();cancelChromeDrag();clearChromeHover();save();super.onPause();
    }
    private android.widget.OverScroller coast;
    private android.view.VelocityTracker velocity;
    private final Runnable animate=new Runnable(){
        public void run(){
            if(coast!=null && coast.computeScrollOffset()){
                pan(coast.getCurrX(),coast.getCurrY());
                stage.postOnAnimation(this);
            }else save();
        }
    };
    private void stopPan(){
        handler.removeCallbacks(hold);
        if(coast!=null)coast.forceFinished(true);
        if(stage!=null)stage.removeCallbacks(animate);
        if(velocity!=null){velocity.recycle();velocity=null;}
    }
    private float downX,downY;
    private int startX,startY;
    private boolean dragged,held;
    private final Runnable hold=()->{held=true;anchorPress(downX,downY);openAnchoredMenu("black-area long press");};
    private boolean background(View v,MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                velocity=android.view.VelocityTracker.obtain();
                velocity.addMovement(e);
                downX=e.getX();downY=e.getY();startX=canvas.panX;startY=canvas.panY;
                dragged=held=false;
                handler.postDelayed(hold,android.view.ViewConfiguration.getLongPressTimeout());
                break;
            case MotionEvent.ACTION_MOVE:
                if(velocity!=null)velocity.addMovement(e);
                float dx=downX-e.getX(),dy=downY-e.getY();
                if(held)break;
                if(Math.hypot(dx,dy)>android.view.ViewConfiguration.get(this).getScaledTouchSlop()){
                    dragged=true;handler.removeCallbacks(hold);
                }
                if(dragged && !fit && maximized==null)pan(startX+Math.round(dx),startY+Math.round(dy));
                break;
            case MotionEvent.ACTION_UP:
                if(!held && !dragged && editing){editing=false;applySize();}
                if(velocity!=null && dragged && !held && !fit && maximized==null && prefs.getBoolean("ws.inertia",false)){
                    velocity.computeCurrentVelocity(1000,2400);
                    coast=new android.widget.OverScroller(this);
                    coast.fling(canvas.panX,canvas.panY,-(int)velocity.getXVelocity(),-(int)velocity.getYVelocity(),
                        0,canvas.width-availableWidth(),0,canvas.height-availableHeight());
                    stage.postOnAnimation(animate);
                }
                // fall through
            case MotionEvent.ACTION_CANCEL:
                if(velocity!=null){velocity.recycle();velocity=null;}
                handler.removeCallbacks(hold);
                Diag.add("BACKGROUND drag="+dragged+" hold="+held+" pan="+canvas.panX+","+canvas.panY);
                save();
        }
        return true;
    }
    private boolean move(Slot s,MotionEvent e){
        Workspace.Box b=s.box;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                moving=s;select(s);bars.invalidate();startX=b.x;startY=b.y;downX=e.getRawX();downY=e.getRawY();break;
            case MotionEvent.ACTION_MOVE:
                b.x=startX+Math.round(e.getRawX()-downX);b.y=startY+Math.round(e.getRawY()-downY);
                for(Slot other:slots)if(other!=s && prefs.getBoolean("ws.snap",true)){
                    Workspace.Box a=other.box;
                    if(Math.abs(b.x-a.x)<gap())b.x=a.x;
                    if(Math.abs(b.y-a.y)<gap())b.y=a.y;
                }
                paint();break;
            case MotionEvent.ACTION_CANCEL:
                moving=null;b.x=startX;b.y=startY;paint();break;
            case MotionEvent.ACTION_UP:
                moving=null;
                for(Slot other:slots)if(other!=s && b.near(other.box,gap())){
                    b.x=startX;b.y=startY;
                    Toast.makeText(this,"Leave space between windows",Toast.LENGTH_SHORT).show();break;
                }
                applySize();snap();break;
        }
        return true;
    }

    private int borderMode;
    private Slot moving;
    private Bars bars;
    private final class Bars extends View{
        final android.graphics.Paint ink=new android.graphics.Paint();
        final android.graphics.Paint edge=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        boolean visible,horizontal;
        final Runnable fade=()->{visible=false;invalidate();};
        Bars(){super(HostActivity.this);ink.setColor(0x99dddddd);
            edge.setStyle(android.graphics.Paint.Style.STROKE);
            edge.setColor(0xA8E5E8EC);
        }
        int setting(){return prefs.getInt("ws.bars",0);}
        void reveal(){
            visible=true;invalidate();removeCallbacks(fade);postDelayed(fade,1250);
        }
        boolean enabled(){return !fit && maximized==null && setting()!=2 && (visible || setting()==1);}
        @Override protected void onDraw(android.graphics.Canvas c){
            // Draw inside the transformed surface bounds in viewport pixels.
            // The overlay already exists for scrollbars. Border state never changes hit testing.
            float stroke=1.25f*getResources().getDisplayMetrics().density;
            edge.setStrokeWidth(stroke);
            float inset=stroke/2;
            for(Slot slot:slots){
                if(maximized!=null && slot!=maximized)continue;
                if(!WindowPlacement.outlined(borderMode,slot==active,
                        moving==slot || positionPanel.isShowing()))continue;
                View v=slot.view;
                float x=v.getX()-getLeft(), y=v.getY()-getTop();
                c.drawRect(x+inset,y+inset,x+v.getWidth()*v.getScaleX()-inset,
                        y+v.getHeight()*v.getScaleY()-inset,edge);
            }
            if(!enabled())return;
            float w=getWidth(),h=getHeight(),t=Ui.dp(getContext(),3);
            if(canvas.width>w)c.drawRoundRect(canvas.panX*w/canvas.width,h-t,(canvas.panX+w)*w/canvas.width,h,t,t,ink);
            if(canvas.height>h)c.drawRoundRect(w-t,canvas.panY*h/canvas.height,w,(canvas.panY+h)*h/canvas.height,t,t,ink);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                if(!enabled())return false;
                int edge=Ui.dp(getContext(),7);
                horizontal=canvas.width>getWidth() && e.getY()>getHeight()-edge;
                if(!horizontal && !(canvas.height>getHeight() && e.getX()>getWidth()-edge))return false;
            }
            if(horizontal)pan(Math.round(e.getX()*canvas.width/getWidth()-getWidth()/2f),canvas.panY);
            else pan(canvas.panX,Math.round(e.getY()*canvas.height/getHeight()-getHeight()/2f));
            if(e.getActionMasked()==MotionEvent.ACTION_UP)save();
            return true;
        }
    }
    void choose(){
        WorkspaceDialog.show(this,"Active app",names(),-1,i->{
            dismissMenus();select(slots.get(i));snap();showMenu("selector");
        });
    }
    // An explicit entry point for D-pad users and devices without mouse hover.
    void openWorkspaceDock() {
        dismissMenus();
        cancelInput();
        stopPan();
        if (workspaceDock != null) { workspaceDock.showForKeyboard(); refreshWindowChrome(); }
    }
    private void cycleWorkspaceApp(int step) {
        if (slots.size() < 2) return;
        int index = DockPolicy.cycle(slots.size(), slots.indexOf(active), step);
        if (index < 0) return;
        stopPan();
        select(slots.get(index));
        snap();
        save();
    }
    private void toggleFitAll() {
        if (slots.isEmpty()) return;
        stopPan();
        cancelInput();
        editing=false;maximized=null;fit=!fit;paint();
    }
    private Workspace.Box[] workspaceBoxes() {
        Workspace.Box[] boxes = new Workspace.Box[slots.size()];
        for (int i=0; i<boxes.length; ++i) boxes[i] = slots.get(i).box;
        return boxes;
    }
    private void showLayoutChoices() {
        if (slots.isEmpty()) return;
        stopPan();
        cancelInput();
        WorkspacePreview.layouts(this, workspaceBoxes(), availableWidth(), availableHeight(),
                gap(), Ui.dp(this,prefs.getInt("ws.margin",16)),
                prefs.getBoolean("ws.center",true), mode,
                Prefs.getPos(prefs,component,true), Prefs.getPos(prefs,component,false), m->{
                    mode=m;editing=false;applySize();snap();
                });
    }
    private void showWorkspaceOverview() {
        if (slots.isEmpty() || canvas.width<=0 || canvas.height<=0) return;
        stopPan();
        cancelInput();
        android.graphics.RectF viewport;
        if (maximized != null) {
            Workspace.Box b = maximized.box;
            viewport = new android.graphics.RectF(b.x,b.y,b.x+b.w,b.y+b.h);
        } else if (fit) {
            viewport = new android.graphics.RectF(0,0,canvas.width,canvas.height);
        } else {
            viewport = new android.graphics.RectF(canvas.panX,canvas.panY,
                    Math.min(canvas.width,canvas.panX+availableWidth()),
                    Math.min(canvas.height,canvas.panY+availableHeight()));
        }
        WorkspacePreview.overview(this, WorkspacePreview.copy(workspaceBoxes()), canvas.width,
                canvas.height, slots.indexOf(active), viewport, names(), i->{
                    if(i>=0 && i<slots.size()) { select(slots.get(i)); snap(); save(); }
                });
    }
    boolean workspaceLocked(){return prefs.getBoolean("ws.locked",false);}
    private void confirmCloseAll() {
        Ui.dialog(this, "Close all apps?", null, new String[]{"Close all", "Cancel"},
                SessionClose.choices(slots, this::cancelInput, Slot::dispose, () -> {
                    save();
                    finish();
                }), 0);
    }

    void workspace(){
        String[] options={"Layout · "+Workspace.MODES[mode], "Window borders",
            fit?"Actual size":"Fit all apps","Center selected app",
            "Spacing · "+prefs.getInt("ws.gap",16)+" dp","Margin · "+prefs.getInt("ws.margin",16)+" dp",
            "Scrollbars · "+new String[]{"Auto-hide","Always","Disabled"}[bars.setting()],
            "Snap edges · "+prefs.getBoolean("ws.snap",true),"Automatically centre windows · "+prefs.getBoolean("ws.center",true),
            "Restore on launch · "+prefs.getBoolean("ws.restore",false),
            "Smooth Canvas Scrolling · "+prefs.getBoolean("ws.inertia",false),"D-pad switches apps · "+prefs.getBoolean("ws.cycle",false),
            "Close all apps",
            workspaceLocked()?"Unlock window positions":"Lock window positions",
            "Dock on hover · "+(prefs.getBoolean("ws.dockHover",true)?"On":"Off"),
            "Saved Workspaces"};
        WorkspaceDialog.show(this,"Workspace",options,12,i->{
            dismissMenus();
            switch(i){
                case 0:showLayoutChoices();return;
                case 1:
                    String[] choices=WindowPlacement.BORDERS.clone();
                    choices[borderMode]="●  "+choices[borderMode];
                    WorkspaceDialog.show(this,"Window borders",choices,-1,value->{
                        borderMode=value;
                        prefs.edit().putInt("ws.borders",value).apply();
                        bars.invalidate();
                    });
                    return;
                case 2:toggleFitAll();return;
                case 3:snap();return;
                case 4:case 5:
                    String key=i==4?"ws.gap":"ws.margin";
                    prefs.edit().putInt(key,prefs.getInt(key,16)%40+8).apply();break;
                case 6:prefs.edit().putInt("ws.bars",(bars.setting()+1)%3).apply();break;
                case 7:case 8:case 9:case 10:case 11:
                    String flag=new String[]{"ws.snap","ws.center","ws.restore","ws.inertia","ws.cycle"}[i-7];
                    prefs.edit().putBoolean(flag,!prefs.getBoolean(flag,i<=8)).apply();break;
                case 12:
                    confirmCloseAll();
                    return;
                case 13:
                    boolean locked=!workspaceLocked();
                    editing=false;
                    prefs.edit().putBoolean("ws.locked",locked).apply();
                    Toast.makeText(this,locked?"Window positions locked":"Window positions unlocked",Toast.LENGTH_SHORT).show();
                    return;
                case 14:
                    prefs.edit().putBoolean("ws.dockHover",!prefs.getBoolean("ws.dockHover",true)).apply();
                    workspace();
                    return;
                case 15:openSavedWorkspaces();return;
            }
            applySize();
            workspace();
        });
    }

    boolean editingLayout(){return editing;}
    boolean isMaximized(){return maximized!=null;}
    private boolean confirmMovement(boolean positionOnly, Runnable move) {
        if (!Workspace.needsConfirmation(mode, slots.size(), positionOnly)) return false;
        GeometrySnapshot before = new GeometrySnapshot();
        Ui.dialog(this, "Switch to Freeform?", "Moving windows manually replaces the current arrangement.",
                new String[]{"Switch to Freeform", "Cancel"}, new Runnable[]{() -> {
                    if (isFinishing() || !before.sameOrder() || before.layout != mode || workspaceLocked()) return;
                    mode = Workspace.FREEFORM;
                    move.run();
                }, null}, -1);
        return true;
    }

    void toggleEdit(){
        if (workspaceLocked()) {
            Toast.makeText(this,"Unlock window positions in Workspace settings first.",Toast.LENGTH_SHORT).show();
            return;
        }
        if (!editing && confirmMovement(false, this::toggleEdit)) return;
        dismissMenus();
        editing=!editing;
        fit=false;
        maximized=null;
        if(editing)Toast.makeText(this,"Drag windows. Tap black to finish.",Toast.LENGTH_LONG).show();
        applySize();
    }
    void toggleMaximize(){
        dismissMenus();
        editing=fit=false;
        maximized=maximized==null?active:null;
        paint();
    }
    void invalidateOutline(){bars.invalidate();}

    /** Diagnostics only (bounded, off by default): display bounds, window, origin, position and hotspot geometry. */
    private void logGeometry(String why) {
        if (!Diag.enabled) return;
        int aw = availableWidth(), ah = availableHeight();
        int[] size = windowSize(percent);
        int[] o = {Math.round(surfaceView.getX()),Math.round(surfaceView.getY())};
        Diag.add("TRANSFORM display="+targetDisplay+" pan="+canvas.panX+","+canvas.panY+" scale="+surfaceView.getScaleX());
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

    private void readPosition(){
        Workspace.Box b=active.box;
        posX=WindowPlacement.fraction(b.x,canvas.panX,availableWidth(),b.w);
        posY=WindowPlacement.fraction(b.y,canvas.panY,availableHeight(),b.h);
    }

    void setPosition(float nx, float ny, boolean persist) {
        if (workspaceLocked()) return;
        // Defer confirmation until slider release, so a drag opens just one dialog.
        if (!persist && Workspace.needsConfirmation(mode, slots.size(), true)) return;
        if (confirmMovement(true, () -> {
            setPosition(nx, ny, true);
            positionPanel.refresh();
        })) return;
        editing=fit=false;
        maximized=null;
        if(slots.size()>1 || mode==Workspace.FREEFORM){
            Workspace.Box b=active.box;
            int[] origin=Position.origin(availableWidth(),availableHeight(),b.w,b.h,nx,ny);
            Workspace.Box[] boxes=new Workspace.Box[slots.size()];
            for(int i=0;i<boxes.length;i++)boxes[i]=slots.get(i).box;
            WindowPlacement.place(b,boxes,origin[0]+canvas.panX,origin[1]+canvas.panY,
                    gap(),Ui.dp(this,prefs.getInt("ws.margin",16)));
            applySize();
            if(persist && (b.x+b.w<=canvas.panX || b.x>=canvas.panX+availableWidth()
                    || b.y+b.h<=canvas.panY || b.y>=canvas.panY+availableHeight()))snap();
            readPosition();
            menu.refresh();
            return;
        }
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
        if(slots.size()>1 || mode==Workspace.FREEFORM)return "Adjustments use Freeform and keep other windows clear.";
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
        if (workspaceLocked()) {
            Toast.makeText(this,"Unlock window positions in Workspace settings first.",Toast.LENGTH_SHORT).show();
            return;
        }
        cancelInput();
        menu.hide();
        if(slots.size()>1 || mode==Workspace.FREEFORM)readPosition();
        positionPanel.show();
        bars.invalidate();
    }

    /** Brings the virtual display in line with the current surface, creating it if needed. */

    private void report(String error){
        if(error!=null)handler.post(()->Toast.makeText(this,error,Toast.LENGTH_LONG).show());
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    /** Sends a touch to the app, using coordinates relative to the window. */
    private void forward(MotionEvent event) {
        if(displayCreated)forward(event,service);
    }
    private void forward(MotionEvent event,IResizeService recipient){
        if(recipient==null)return;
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
        try{recipient.injectMotion(copy,event.getActionButton());}
        catch(RemoteException e){Diag.err("pointer",e);}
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
        float sx = e.getX()*surfaceView.getScaleX() + surfaceView.getX(), sy = e.getY()*surfaceView.getScaleY() + surfaceView.getY();
        if (hotspot.state == HotspotGesture.IDLE) {
            if (!Shortcuts.hotspotOn || a != MotionEvent.ACTION_DOWN || e.getPointerCount() != 1 || anyMenu()) return false;
            int b = e.getButtonState();
            boolean primary = b == 0 || ((b & MotionEvent.BUTTON_PRIMARY) != 0
                    && (b & (MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_TERTIARY)) == 0);
            if (!primary || !hotspot.down(sx, sy, hotspotRect(), 12 * density())) return false;
            anchorPress(sx, sy);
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
            // High-rate pointers can send hundreds of stationary moves before the
            // hold timer. Keep DOWN and the newest sample without growing the queue.
            int last = hotBuf.size() - 1;
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE &&
                    hotBuf.get(last).getActionMasked() == MotionEvent.ACTION_MOVE) {
                hotBuf.remove(last).recycle();
            } else {
                handler.removeCallbacks(hotTimer);
                hotspot.reset();
                replayHot(e);
                return true;
            }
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
        if(ev.getActionMasked()==MotionEvent.ACTION_DOWN)stopPan();
        if (mouseShortcut(ev)) return true;
        if (workspaceDock != null) workspaceDock.outsidePress(ev);
        trackChromeTouch(ev);
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if(bars!=null && (ev.getX()>stage.getWidth()-24 || ev.getY()>stage.getHeight()-24))bars.reveal();
        if (mouseShortcut(ev)) return true;
        if (workspaceDock != null) workspaceDock.observe(ev, anyMenu());
        trackChromeHover(ev);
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
        int code=event.getKeyCode();
        // Only an explicitly opened dock owns D-pad navigation; hover alone never changes app routing.
        if (!menuOpen && workspaceDock != null && workspaceDock.ownsNavigation(code))
            return super.dispatchKeyEvent(event);
        if(!menuOpen && slots.size()>1 && prefs.getBoolean("ws.cycle",false) &&
                (code==KeyEvent.KEYCODE_DPAD_LEFT || code==KeyEvent.KEYCODE_DPAD_RIGHT)){
            if(event.getAction()==KeyEvent.ACTION_DOWN && event.getRepeatCount()==0){
                int step=code==KeyEvent.KEYCODE_DPAD_LEFT?-1:1;
                select(slots.get((slots.indexOf(active)+step+slots.size())%slots.size()));
                snap();
            }
            return true;
        }
        if(editing && !menuOpen)return super.dispatchKeyEvent(event);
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
            if (anyMenu()) backFromMenu();
            else if(workspaceDock!=null && workspaceDock.keyboardOpen())workspaceDock.hide();
            else if(editing){editing=false;applySize();} else sendBack();
        }
        return true; // repeats and release are consumed so Back never fires twice
    }

    private boolean subMenuShowing() {
        return inputMenu.isShowing() || shortcutPanel.isShowing() || positionPanel.isShowing()
                || ratioPanel.isShowing() || scalingPanel.isShowing() || presetPanel.isShowing();
    }

    private boolean anyMenu() {
        return menu.isShowing() || subMenuShowing();
    }

    /** One level up: submenus return to the control panel, the control panel closes. */
    private void backFromMenu() {
        if (subMenuShowing()) backToPanel(); else dismissMenus();
    }

    void backToPanel() {
        inputMenu.hide();
        shortcutPanel.hide();
        positionPanel.hide();
        ratioPanel.hide();
        scalingPanel.hide();
        presetPanel.hide();
        menu.show();
    }

    void dismissMenus() {
        menu.hide();
        inputMenu.hide();
        shortcutPanel.hide();
        positionPanel.hide();
        ratioPanel.hide();
        scalingPanel.hide();
        presetPanel.hide();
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
        anchorWindow();
        openAnchoredMenu(source);
    }

    private void openAnchoredMenu(String source) {
        if (workspaceDock != null) workspaceDock.hide();
        stopPan();
        // A recognised corner press must continue swallowing events through UP.
        if (hotspot.state == HotspotGesture.CONSUMED) {
            if (router != null) router.cancelAll();
        } else cancelInput();
        if (tips != null) tips.dismiss();
        Diag.add("MENU open via " + source);
        logGeometry("menu open");
        menu.show();
    }

    void openInputMenu() {
        cancelInput();
        menu.hide();
        inputMenu.show();
    }

    void openRatioPanel() { cancelInput(); menu.hide(); ratioPanel.show(); }
    void openScalingPanel() { cancelInput(); menu.hide(); scalingPanel.show(); }
    void openPresetPanel() { cancelInput(); menu.hide(); presetPanel.show(); }

    /** Remembers a successful hosted-app launch (most recent first, no duplicates, 20 max). Never on failure. */
    private void recordRecent(String component) {
        java.util.List<String> l = AppLists.parse(Prefs.safeString(prefs, "g.recent"));
        AppLists.pushRecent(l, component);
        prefs.edit().putString("g.recent", AppLists.serialize(l)).apply();
    }

    void openShortcutPanel() {
        cancelInput();
        menu.hide();
        inputMenu.hide();
        positionPanel.hide();
        ratioPanel.hide();
        scalingPanel.hide();
        presetPanel.hide();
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
        if(Diag.enabled && watch!=null)watch.inspect();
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
        final String component=this.component;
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
        if (anyMenu()) backFromMenu();
        else if(workspaceDock!=null && workspaceDock.keyboardOpen())workspaceDock.hide();
        else if(editing){editing=false;applySize();} else sendBack();
    }

    @Override
    protected void onDestroy() {
        if(workspaceDock!=null)workspaceDock.hide();
        if(menu!=null)menu.cancelPending();
        if(scalingPanel!=null)scalingPanel.cancelPending();
        if(watch!=null)watch.stop();
        cancelChromeDrag();
        Diag.add("HOST shutdown");
        if (tips != null) tips.dismiss();
        handler.removeCallbacksAndMessages(null);
        clearPreview();
        cancelInput();
        ShortcutLearn.cancel();
        pullServiceLog();
        service = null;
        for(Slot s:slots)s.dispose();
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
