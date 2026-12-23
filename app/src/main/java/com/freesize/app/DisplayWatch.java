package com.freesize.app;

import android.app.Activity;
import android.hardware.display.DisplayManager;
import android.view.Display;

/** External HDMI can mirror a different logical display. Never use its ID for injection. */
final class DisplayWatch implements DisplayManager.DisplayListener {
    private final Activity activity;
    private final DisplayManager manager;
    private final Runnable layout;
    DisplayWatch(Activity a,Runnable layout){
        activity=a;
        this.layout=layout;
        manager=a.getSystemService(DisplayManager.class);
        manager.registerDisplayListener(this,null);
        inspect();
    }
    void stop(){manager.unregisterDisplayListener(this);}
    void inspect(){
        if(Diag.enabled){
            Display host=activity.getDisplay();
            Diag.add("HOST display="+(host==null?-1:host.getDisplayId())+
                " bounds="+activity.getWindowManager().getCurrentWindowMetrics().getBounds()+
                " dpi="+activity.getResources().getConfiguration().densityDpi+
                " orientation="+activity.getResources().getConfiguration().orientation);
            for(Display display:manager.getDisplays()){
                Display.Mode mode=display.getMode();
                Diag.add("DISPLAY id="+display.getDisplayId()+" hdmi="+display.getName().toUpperCase(java.util.Locale.ROOT).contains("HDMI")+
                    " mode="+mode.getModeId()+" "+mode.getPhysicalWidth()+"x"+mode.getPhysicalHeight()+
                    " hz="+mode.getRefreshRate());
            }
        }
        layout.run();
    }
    public void onDisplayChanged(int id){inspect();}
    public void onDisplayAdded(int id){inspect();}
    public void onDisplayRemoved(int id){Diag.add("DISPLAY removed "+id);inspect();}
}
