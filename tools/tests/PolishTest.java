package com.freesize.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PolishTest {
    public static void main(String[] args) {
        assert Prefs.OWN_FOCUS_DEFAULT == 2;
        assert Shortcuts.hotspotOn && Shortcuts.corner == Shortcuts.BOTTOM_LEFT;
        assert Workspace.AUTOMATIC == 0;
        assert WindowPlacement.outlined(WindowPlacement.ALWAYS, false, false);
        for (int[] display : new int[][]{{1920,1080},{1920,1200},{2560,1080},{3840,1080},{1920,2160}}) {
            int w = display[0]-40, h = display[1]-80;
            MenuAnchor a = new MenuAnchor();
            a.window(-200,100,800,400,w,h);
            assert a.left(w,300,14)==150 && a.top(h,100,14)==250;
            assert a.left(w,200,14)==200; // narrower child, same centre
            a.window(w/2f-100,h/2f-50,200,100,w,h);
            assert a.left(w,400,14)==w/2-200 && a.top(h,200,14)==h/2-100;
            a.point(5,h+10,w,h);
            assert a.left(w,840,21)==21 && a.top(h,500,21)==h-521;
            a.point(w/2f,h,w,h);
            assert a.left(w,540,21)==w/2-270 && a.top(h,500,21)==h-521;
            assert a.top(h,h,21)==0;
            Workspace.Box[] pair = {new Workspace.Box(300,300),new Workspace.Box(300,300)};
            new Workspace().layout(pair,w,h,10,10,Workspace.AUTOMATIC,true);
            assert (pair[0].y==pair[1].y)==(w>h);
            assert (pair[0].x==pair[1].x)==(h>w);
        }
        for (int mode=0; mode<Workspace.MODES.length; mode++) {
            assert Workspace.needsConfirmation(mode,3,true)==(mode!=Workspace.FREEFORM);
            assert Workspace.needsConfirmation(mode,1,false)==(mode!=Workspace.FREEFORM);
            assert !Workspace.needsConfirmation(mode,1,true);
        }
        List<Integer> slots = new ArrayList<>(Arrays.asList(1,2,3));
        List<Integer> events = new ArrayList<>();
        Runnable[] choices = SessionClose.choices(slots, () -> events.add(0), events::add, () -> {
            assert slots.isEmpty();
            events.add(4);
        });
        assert choices[1]==null && events.isEmpty() && slots.size()==3;
        choices[0].run();
        choices[0].run();
        assert events.equals(Arrays.asList(0,1,2,3,4));
        System.out.println("Anchors, layout, defaults and confirmed session release passed");
    }
}
