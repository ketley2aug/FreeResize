package com.freesize.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.Map;

/** Included only in the isolated package assembled by upgrade-check.sh. */
public final class UpgradeCheck extends Instrumentation {
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        Bundle result = new Bundle();
        try {
            Context context = getTargetContext();
            if (!"com.freesize.upgradecheck".equals(context.getPackageName()))
                throw new IllegalStateException("Unexpected target");
            String id = "test.fixture/.Window";
            SharedPreferences p = Prefs.get(context);
            String phase = args.getString("phase");
            if ("seed".equals(phase)) {
                Prefs.migrate(context);
                Prefs.initializeApp(p,id);
                if (!p.edit().putInt("ownFocusMode",1).putBoolean("g.hs.on",false)
                        .putInt("g.hs.corner",1).putInt("ws.mode",3).putInt(id+"/w",9).putInt(id+"/h",16).putInt(id+"/percent",67)
                        .putFloat(id+"/px",.23f).putFloat(id+"/py",.72f)
                        .putInt(id+"/dmode",2).putInt(id+"/dval",115)
                        .putInt(id+"/in.profile",1).putInt(id+"/in.dpad",3)
                        .putString("g.recent",id+"\n").putString("fixture","seeded").commit())
                    throw new IllegalStateException("Write failed");
            }
            Map<String,?> before=p.getAll();
            Prefs.migrate(context);
            Prefs.initializeApp(p,id);
            InputConfig input=new InputConfig();
            input.load(p,id);
            if(p.getInt("ownFocusMode",-1)!=1 || p.getBoolean("g.hs.on",true)
                    || p.getInt("g.hs.corner",-1)!=1 || p.getInt("ws.mode",-1)!=3
                    || !before.equals(p.getAll()) || !"seeded".equals(p.getString("fixture",""))
                    || p.getInt(id+"/w",0)!=9 || p.getInt(id+"/h",0)!=16
                    || p.getInt(id+"/percent",0)!=67 || Prefs.getPos(p,id,true)!=.23f
                    || Prefs.getPos(p,id,false)!=.72f || Prefs.appDMode(p,id)!=2
                    || Prefs.appDVal(p,id)!=115 || input.profile!=1 || input.dpad!=3
                    || !java.util.Collections.singletonList(id).equals(AppLists.parse(p.getString("g.recent",""))))
                throw new IllegalStateException("Preference mismatch");
            // Android XML serialization can append indentation after a trailing newline.
            // Compare the on-disk form between separate processes across the update too.
            if ("baseline".equals(phase)) {
                if (!p.edit().putInt("fixture.recentHash",p.getString("g.recent","").hashCode()).commit())
                    throw new IllegalStateException("Baseline write failed");
            }
            if ("upgrade".equals(phase) && p.getInt("fixture.recentHash",-1)!=p.getString("g.recent","").hashCode())
                throw new IllegalStateException("Recent list changed between installs");
            if("upgrade".equals(phase) && (p.contains("ws.borders") ||
                    !p.edit().putInt("ws.borders",2).commit()))
                throw new IllegalStateException("Border initialization failed");
            if("restart".equals(phase) && p.getInt("ws.borders",-1)!=2)
                throw new IllegalStateException("Border persistence failed");
            result.putString("result","PASS "+phase);
            finish(-1,result);
        } catch(Throwable error) {
            result.putString("result","FAIL "+error);
            finish(0,result);
        }
    }
}
