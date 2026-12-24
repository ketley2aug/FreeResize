package com.freesize.app;

final class TipStateTest {
    public static void main(String[] args) {
        check(TipState.next(false, 0, 0) == 0, "no tips without apps");
        check(TipState.next(false, 0, 1) == TipState.WINDOW, "first window");
        int shown = TipState.shown(0, TipState.WINDOW);
        check(TipState.next(false, shown, 1) == 0, "no repetition");
        check(TipState.next(false, shown, 2) == TipState.WORKSPACE, "workspace tip");
        for (int windows = 0; windows <= 3; windows++)
            check(TipState.next(true, shown, windows) == 0, "skip all tips persists");
        shown = TipState.shown(shown, TipState.WORKSPACE);
        check(TipState.next(false, shown, 3) == 0, "manual revisit does not repeat auto hints");
        check(TipState.next(false, 0, 3) == TipState.WINDOW, "start with workspace");
        System.out.println("TipStateTest passed");
    }
    static void check(boolean ok, String name) { if (!ok) throw new AssertionError(name); }
}
