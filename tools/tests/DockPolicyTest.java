package com.freesize.app;

/** No Android runtime needed: hover area, tiny or unusual viewports and navigation boundaries. */
public final class DockPolicyTest {
    private static int count;
    private static void check(boolean truth, String name) {
        if (!truth) throw new AssertionError(name);
        count++;
    }
    public static void main(String[] args) {
        int[][] resolutions = {{1920,1080}, {1920,1200}, {2560,1080}, {3840,1080},
                {1920,2160}, {2560,1200}, {3840,1200}, {1713,947}, {100,75}};
        for (int[] r : resolutions) {
            int w = r[0], h = r[1], edge=14, half=150;
            check(DockPolicy.reveal(w/2f, h-1, w,h,edge,half), "bottom centre enters");
            check(!DockPolicy.reveal(w/2f, h-edge-1, w,h,edge,half), "outside activation strip");
            check(!DockPolicy.reveal(w/2f, h, w,h,edge,half), "outside viewport");
            check(!DockPolicy.reveal(-1, h-1, w,h,edge,half), "negative x");
            check(!DockPolicy.reveal(0,h-1,w,h,edge,half),"unmodified left corner");
            check(!DockPolicy.reveal(w-1,h-1,w,h,edge,half),"unmodified right corner");
        }
        check(!DockPolicy.reveal(0,0,0,0,14,150),"empty stage");
        check(DockPolicy.inside(100,100,80,80,120,120,0),"real control hit");
        check(!DockPolicy.inside(130,100,80,80,120,120,0),"outside press");
        check(DockPolicy.inside(130,100,80,80,120,120,12),"hover bridge");
        check(!DockPolicy.inside(0,0,0,0,0,0,12),"not yet laid out");
        check(DockPolicy.cycle(3,2,1)==0,"wrap forward");
        check(DockPolicy.cycle(3,0,-1)==2,"wrap backward");
        check(DockPolicy.cycle(2,0,1)==1,"next app");
        check(DockPolicy.cycle(1,0,1)==0,"single app");
        check(DockPolicy.cycle(0,0,1)==-1,"no apps");
        check(DockPolicy.cycle(3,-1,1)==0,"invalid current");
        check(DockPolicy.cycle(3,2,Integer.MAX_VALUE)==0,"overflow-safe cycling");
        System.out.println("Dock policy: "+count+" checks passed");
    }
}
