package com.freesize.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class NamedWorkspacesTest {
    private static NamedWorkspaces.Window a(String id, float x, float y) {
        return new NamedWorkspaces.Window(id,75,16,9,.25f,.75f,x,y);
    }
    private static NamedWorkspaces.Snapshot snapshot(String name, int mode, List<NamedWorkspaces.Window> windows) {
        return new NamedWorkspaces.Snapshot(name,windows.get(0).id,mode,16,16,.4f,.7f,16f/9,true,false,windows);
    }
    private static boolean near(float a, float b) { return Math.abs(a-b)<.001f; }

    public static void main(String[] args) {
        List<NamedWorkspaces.Window> windows=Arrays.asList(a("org.chrome/.Main",.2f,.1f),
                new NamedWorkspaces.Window("org.docs/.Main",65,9,16,.5f,.5f,.9f,.2f),
                new NamedWorkspaces.Window("org.clock/.Clock",100,0,0,0,0,1.4f,.1f));
        NamedWorkspaces.Snapshot source=snapshot("Work | Play",4,windows);
        List<NamedWorkspaces.Snapshot> first=new ArrayList<>();
        first.add(source);
        first.add(snapshot("Video",2,Collections.singletonList(windows.get(2))));
        String data=NamedWorkspaces.serialize(first);
        List<NamedWorkspaces.Snapshot> restored=NamedWorkspaces.parse(data);
        assert restored.size()==2;
        assert restored.get(0).name.equals("Work   Play");
        assert restored.get(0).windows.size()==3;
        assert restored.get(0).windows.get(1).rw==9 && restored.get(0).windows.get(1).rh==16;
        assert restored.get(0).windows.get(2).rw==0 && restored.get(0).windows.get(2).rh==0;
        assert restored.get(0).windows.get(2).pct==100;
        assert restored.get(0).selected.equals("org.chrome/.Main");
        assert restored.get(0).mode==4;
        assert near(restored.get(0).panX,.4f) && near(restored.get(0).panY,.7f);
        assert near(restored.get(0).windows.get(0).px,.25f);
        assert data.equals(NamedWorkspaces.serialize(restored));
        assert NamedWorkspaces.parse("99|future\ncorrupt\n"+data).size()==2;
        assert NamedWorkspaces.parse(data.replace("0.4|0.7","NaN|0.7")).isEmpty();
        assert NamedWorkspaces.parse(data+data).size()==2;
        assert NamedWorkspaces.uniqueName(restored,"video",-1).equals("video 2");
        assert NamedWorkspaces.uniqueName(restored,"video",1).equals("video");
        assert source.withName("New").name.equals("New") && source.name.equals("Work   Play");
        assert NamedWorkspaces.cleanName("Long workspace name beyond max characters").length()<=NamedWorkspaces.NAME_MAX;

        boolean bad=false;
        try { snapshot("Duplicate", 0, Arrays.asList(a("pkg/.A",0,0),a("pkg/.B",0,0))); }
        catch (IllegalArgumentException expected) { bad=true; }
        assert bad;

        int[] widths={1920,1920,2560,3840,1920,2560,3840,1366};
        int[] heights={1080,1200,1080,1080,2160,1200,1200,768};
        int count=0;
        for (int i=0;i<widths.length;i++) {
            int width=widths[i], height=heights[i];
            for (int mode=0;mode<5;mode++) for (int n=1;n<=3;n++) {
                NamedWorkspaces.Snapshot s=snapshot("Screen",mode,windows.subList(0,n));
                Workspace.Box[] boxes=new Workspace.Box[n];
                Workspace canvas=NamedWorkspaces.preview(s,width,height,boxes);
                assert canvas.width>=width && canvas.height>=height;
                for (int j=0;j<boxes.length;j++) {
                    Workspace.Box b=boxes[j];
                    assert b.x>=0 && b.y>=0 && b.x+b.w<=canvas.width && b.y+b.h<=canvas.height;
                    for(int k=0;k<j;k++) assert !b.near(boxes[k],0);
                }
                int x=NamedWorkspaces.restorePan(s.panX,canvas.width,width);
                int y=NamedWorkspaces.restorePan(s.panY,canvas.height,height);
                assert x>=0 && x<=canvas.width-width && y>=0 && y<=canvas.height-height;
                count++;
            }
        }
        assert windows.get(0).xAt(3840)==768 && windows.get(0).yAt(2160)==216;
        assert near(NamedWorkspaces.offsetFraction(768,3840),.2f);
        assert near(NamedWorkspaces.panFraction(500,2000,1000),.5f);
        assert NamedWorkspaces.restorePan(.5f,4000,2000)==1000;
        assert NamedWorkspaces.restorePan(.5f,1000,2000)==0;
        List<NamedWorkspaces.Snapshot> tooMany=new ArrayList<>();
        for (int i=0; i<25; i++) tooMany.add(snapshot("Workspace "+i,0,Collections.singletonList(windows.get(0))));
        assert NamedWorkspaces.parse(NamedWorkspaces.serialize(tooMany)).size()==NamedWorkspaces.MAX;
        assert AppLists.isFreeSizePackage("com.freesize.app");
        assert AppLists.isFreeSizePackage("com.freesize.dev.integration");
        assert AppLists.isFreeSizePackage("com.freesize.dev.polish");
        assert AppLists.isFreeSizePackage("com.freesize.dev.d");
        assert !AppLists.isFreeSizePackage("com.freesize.other");
        System.out.println("Named workspace checks passed, "+count+" display/layout/slot combinations.");
    }
}
