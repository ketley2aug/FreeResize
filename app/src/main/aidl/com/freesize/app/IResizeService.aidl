package com.freesize.app;

import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;

// Runs inside the Shizuku user service (shell identity).
interface IResizeService {
    int createDisplay(in Surface surface, int width, int height, int dpi, boolean ownFocus) = 1;
    void resizeDisplay(int width, int height, int dpi) = 2;
    void setSurface(in Surface surface) = 3;
    void releaseDisplay() = 4;
    // Returns null on success, otherwise the error text.
    String launch(String component, boolean forceStop) = 5;
    oneway void injectMotion(in MotionEvent event, int actionButton) = 6;
    oneway void pressBack() = 7;

    oneway void injectKey(in KeyEvent event) = 8;
    void setDiag(boolean on) = 9;
    String drainDiag(int maxChars) = 10;
    String focusReport() = 11;
    IBinder openSession() = 12;

    void destroy() = 16777114; // reserved by Shizuku
}
