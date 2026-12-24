package com.freesize.app;

public class ChromeMetricsTest {
    public static void main(String[] args) {
        int checks=0;
        for(float density:new float[]{.75f,1f,1.25f,1.5f,2f,2.625f,3f,4f}) {
            int item=Math.round(ChromeMetrics.WINDOW_ITEM*density);
            int pad=Math.round(ChromeMetrics.WINDOW_PAD*density);
            int gap=Math.round(ChromeMetrics.WINDOW_GAP*density);
            int sep=Math.max(1,Math.round(ChromeMetrics.SEPARATOR*density));
            int normal=ChromeMetrics.width(8,2,item,pad,gap,sep);
            int compact=item+2*pad;
            assert normal==8*item+9*gap+2*sep+2*pad;
            assert ChromeMetrics.width(1,0,item,pad,gap,sep)==compact;
            for(int[] display:new int[][]{{1920,1080},{1920,1200},{2560,1080},{3840,1080},{1920,2160}}) {
                for(int w:new int[]{compact-1,compact,normal-1,normal,display[0]}) {
                    WindowChromeGeometry.Anchor a=WindowChromeGeometry.anchor(0,0,w,display[1],
                            0,0,display[0],display[1],normal,compact,compact,3,10);
                    if(w<compact)assert a==null;
                    else {
                        assert a!=null && a.width==(w<normal?compact:normal);
                        assert a.x>=0 && a.x+a.width<=w && a.y+a.height<=display[1];
                        assert a.contains(a.x+a.width/2f,a.y+a.height/2f);
                    }
                    checks++;
                }
            }
        }
        assert AppLists.isFreeSizePackage("com.freesize.dev.visual");
        assert !AppLists.isFreeSizePackage("com.freesize.dev.unrelated");
        System.out.println("ChromeMetricsTest: "+checks+" viewport/density cases passed");
    }
}
