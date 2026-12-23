package com.freesize.app;
import static com.freesize.app.Workspace.*;
public class WorkspaceTest {
    public static void main(String[] args){
        int count=0;
        for(int[] size:new int[][]{{1920,1080},{1920,1200},{2560,1080},{2560,1200},
                {3840,1080},{3840,1200},{1920,2160},{1713,947}})
        for(int n=1;n<=3;n++)for(int pattern=0;pattern<3;pattern++)
        for(int mode=0;mode<5;mode++)for(int gap:new int[]{8,48})
        for(int pct:new int[]{30,75,100}){
            int w=size[0],h=size[1];
            Workspace canvas=new Workspace();
            Box[] boxes=new Box[n];
            for(int i=0;i<n;i++){
                boolean portrait=pattern==1 || pattern==2 && i==0;
                int[] s=Sizing.window(w,h,portrait?9:16,portrait?16:9,pct-i*5);
                boxes[i]=new Box(s[0],s[1]);
                boxes[i].y=-100*i;
            }
            canvas.layout(boxes,w,h,gap,12,mode,true);
            float f=canvas.fit(w,h);
            assert f*canvas.width<=w+.01 && f*canvas.height<=h+.01;
            for(int i=0;i<n;i++){
                Box b=boxes[i];
                assert b.x>=12 && b.y>=12 && b.x+b.w<=canvas.width-12 && b.y+b.h<=canvas.height-12;
                for(int j=0;j<i;j++)assert !b.near(boxes[j],gap);
            }
            canvas.pan(Integer.MAX_VALUE,-1,w,h);
            assert canvas.panX==canvas.width-w && canvas.panY==0;
            canvas.layout(new Box[]{new Box(100,100)},h,w,gap,12,mode,true);
            assert canvas.panX==0 && canvas.width==h && canvas.height==w;
            count++;
        }
        System.out.println(count+" simulated workspace cases passed");
    }
}
