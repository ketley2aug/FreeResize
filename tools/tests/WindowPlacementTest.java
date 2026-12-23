package com.freesize.app;

import static com.freesize.app.Workspace.Box;
import static com.freesize.app.WindowPlacement.*;

public class WindowPlacementTest {
    public static void main(String[] args) {
        for (boolean selected : new boolean[]{true,false}) {
            for (boolean positioning : new boolean[]{true,false}) {
                assert !outlined(OFF,selected,positioning);
                assert outlined(ALWAYS,selected,positioning);
                assert outlined(POSITIONING,selected,positioning) == (selected && positioning);
            }
        }
        assert fraction(125,25,400,200)==0.5f;
        assert fraction(-1,0,400,200)==0;
        assert fraction(300,0,400,200)==1;
        assert fraction(0,0,200,200)==0.5f;
        int cases=0;
        for (int[] size:new int[][]{{1920,1080},{1920,1200},{2560,1080},{2560,1200},
                {3840,1080},{3840,1200},{1920,2160},{1713,947}}) {
            int w=size[0], h=size[1];
            for (int count=1;count<=3;count++) for(int mode=0;mode<5;mode++)
            for (int index=0;index<count;index++) for(int preset=0;preset<9;preset++) {
                Workspace workspace=new Workspace();
                Box[] boxes=new Box[count];
                for(int i=0;i<count;i++) {
                    int[] dims=Sizing.window(w,h,i==1?9:16,i==1?16:9,75);
                    boxes[i]=new Box(dims[0],dims[1]);
                }
                workspace.layout(boxes,w,h,24,24,mode,true);
                workspace.pan(w/3,h/3,w,h);
                int[] oldX=new int[count],oldY=new int[count];
                for(int i=0;i<count;i++){oldX[i]=boxes[i].x;oldY[i]=boxes[i].y;}
                Box b=boxes[index];
                int width=b.w,height=b.h;
                int[] requested=Position.origin(w,h,width,height,Position.presetX(preset),Position.presetY(preset));
                place(b,boxes,requested[0]+workspace.panX,requested[1]+workspace.panY,24,24);
                int x=b.x,y=b.y;
                workspace.layout(boxes,w,h,24,24,4,true);
                assert b.x==x && b.y==y && b.w==width && b.h==height;
                for(int i=0;i<count;i++)if(i!=index){
                    assert boxes[i].x==oldX[i] && boxes[i].y==oldY[i];
                    assert !boxes[i].near(b,24);
                }
                cases++;
            }
        }
        Box a=new Box(100,100), b=new Box(100,100);
        b.x=120;b.y=120;
        place(a,new Box[]{a,b},125,120,8,8);
        assert a.x==228 && a.y==120;
        place(a,new Box[]{a,b},500,430,8,8);
        assert a.x==500 && a.y==430;
        System.out.println(cases+" placement cases and border policy passed");
    }
}
