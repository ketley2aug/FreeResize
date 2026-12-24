package com.freesize.app;

/** Logical pixels. No canvas-sized rendering allocation. */
final class Workspace {
    static final int AUTOMATIC = 0, FREEFORM = 4;

    static boolean needsConfirmation(int mode, int count, boolean positionOnly) {
        return mode != FREEFORM && (!positionOnly || count > 1);
    }

    static final String[] MODES = {"Automatic", "Horizontal", "Vertical", "Mixed", "Freeform"};
    static final class Box {
        int x,y,w,h;
        Box(int w,int h){this.w=w;this.h=h;}
        boolean near(Box b,int gap){
            return x < b.x+b.w+gap && b.x < x+w+gap && y < b.y+b.h+gap && b.y < y+h+gap;
        }
    }
    int width,height,panX,panY;
    static int clamp(int v,int max){return Math.max(0,Math.min(v,max));}
    void pan(int x,int y,int w,int h){
        panX=clamp(x,width-w);
        panY=clamp(y,height-h);
    }
    float fit(int w,int h){return Math.min(1f,Math.min((float)w/width,(float)h/height));}

    void layout(Box[] boxes,int w,int h,int gap,int margin,int mode,boolean center){
        int n=boxes.length;
        double best=Double.MAX_VALUE;
        // Try each singleton paired with a horizontal or vertical group.
        for(int k=0;k<(n==3?8:2);k++){
            if(mode==1 && k!=0 || mode==2 && k!=1 || mode==3 && n==3 && k<2) continue;
            Box[] trial=new Box[n];
            for(int i=0;i<n;i++) {
                Box b=boxes[i], t=trial[i]=new Box(b.w,b.h);
                if(mode==FREEFORM){
                    t.x=b.x;t.y=b.y;
                    for(int j=0;j<i;j++) if(t.near(trial[j],gap)){
                        t.x=trial[j].x+trial[j].w+gap;
                        j=-1;
                    }
                }else if(k<2 && i>0){
                    Box prev=trial[i-1];
                    if(k==0)t.x=prev.x+prev.w+gap;
                    else t.y=prev.y+prev.h+gap;
                }
            }
            if(k>=2 && mode!=FREEFORM){
                int a=(k-2)/2;
                Box single=trial[a], b=trial[(a+1)%3], c=trial[(a+2)%3];
                if(k%2==0){
                    b.y=c.y=single.h+gap;c.x=b.w+gap;
                }else{
                    b.x=c.x=single.w+gap;c.y=b.h+gap;
                }
            }
            int l=Integer.MAX_VALUE,t=Integer.MAX_VALUE,r=Integer.MIN_VALUE,d=Integer.MIN_VALUE;
            for(Box b:trial){
                l=Math.min(l,b.x);t=Math.min(t,b.y);
                r=Math.max(r,b.x+b.w);d=Math.max(d,b.y+b.h);
            }
            if(mode!=FREEFORM && k<2 && center){
                for(Box b:trial){
                    if(k==0)b.y=(d-b.h)/2;
                    else b.x=(r-b.w)/2;
                }
            }
            // A freeform window may be intentionally offset within unused space.
            if(mode==FREEFORM){
                l=Math.min(l,margin);t=Math.min(t,margin);
                center=false;
            }
            int cw=r-l+2*margin,ch=d-t+2*margin;
            double score=Math.max(1.,(double)cw/w)*Math.max(1.,(double)ch/h)
                    +0.001*Math.max((double)cw/w,(double)ch/h);
            // Prefer the viewport's long axis when the overflow costs are comparable.
            // Mixed layouts remain available when they substantially reduce panning.
            if (mode == AUTOMATIC && w != h && k != (w > h ? 0 : 1))
                score *= k < 2 ? 1.20 : 1.10;
            if(score<best){
                best=score;width=Math.max(w,cw);height=Math.max(h,ch);
                for(int i=0;i<n;i++){
                    boxes[i].x=trial[i].x-l+margin+(center?(width-cw)/2:0);
                    boxes[i].y=trial[i].y-t+margin+(center?(height-ch)/2:0);
                }
            }
            if(mode==FREEFORM)break;
        }
        pan(panX,panY,w,h);
    }
}
