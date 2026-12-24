package com.freesize.app;

public class WindowChromeGeometryTest {
    private static int checks;
    private static void check(boolean ok,String desc){
        checks++;
        if(!ok)throw new AssertionError(desc);
    }

    public static void main(String[] args){
        int[][] sizes={{1920,1080},{1920,1200},{2560,1080},{3840,1080},{1920,2160},{2560,1200},{3840,1200},{1713,947}};
        int[][] windows={{0,0,1000,500},{80,65,1000,500},{90,0,120,300},
            {-200,90,500,600},{250,90,500,600},{1500,90,1000,400},
            {350,-150,900,600},{-1000,90,500,200},{10,-1000,900,600}};
        for(int[] size:sizes)for(int inset:new int[]{0,12,44})for(int[] bounds:windows){
            WindowChromeGeometry.Anchor a=WindowChromeGeometry.anchor(bounds[0],bounds[1],bounds[2],bounds[3],
                inset,inset,size[0]-inset,size[1]-inset,278,40,40,3,10);
            if(a==null)continue;
            check(a.x>=inset && a.y>=inset,"upper/left bounds");
            check(a.x+a.width<=size[0]-inset && a.y+a.height<=size[1]-inset,"lower/right bounds");
            check(a.width==278 || a.width==40,"normal or compact controls");
            check(a.contains(a.x+a.width/2f,a.y+a.height/2f),"toolbar hit rect");
            check(a.trigger(a.x+a.width/2f,a.y+a.height/2f),"trigger reaches toolbar");
        }
        WindowChromeGeometry.Anchor full=WindowChromeGeometry.anchor(0,0,1920,1080,0,0,1920,1080,278,40,40,3,10);
        check(full.x==821 && full.y==0,"fullscreen top centering");
        WindowChromeGeometry.Anchor margin=WindowChromeGeometry.anchor(200,150,800,400,0,0,1920,1080,278,40,40,3,10);
        check(margin.y+margin.height+3==150,"above window if margin exists");
        WindowChromeGeometry.Anchor thin=WindowChromeGeometry.anchor(40,50,100,400,0,0,1920,1080,278,40,40,3,10);
        check(thin.width==40,"narrow fallback");
        check(WindowChromeGeometry.anchor(-500,30,400,400,0,0,1920,1080,278,40,40,3,10)==null,"never target offscreen app");
        check(!WindowChromeGeometry.visible(0,true,false,false),"auto only on hover");
        check(WindowChromeGeometry.visible(0,false,true,false),"nonselected hover");
        check(WindowChromeGeometry.visible(1,true,false,false),"selected mode");
        check(!WindowChromeGeometry.visible(1,false,true,false),"selected mode only selected");
        check(WindowChromeGeometry.visible(2,false,false,false),"always mode");
        check(WindowChromeGeometry.visible(0,false,false,true),"keep drag handle visible");
        check(WindowChromeGeometry.mode(-9)==0 && WindowChromeGeometry.mode(8)==0,"bad pref defaults safely");
        System.out.println("WindowChromeGeometryTest: "+checks+" checks passed");
    }
}
