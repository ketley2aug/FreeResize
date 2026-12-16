package com.freesize.app;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.MotionEvent;

/** Gives every FreeSize screen the temporary shortcut-learning hooks (no background monitoring). */
abstract class BaseActivity extends Activity {
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (ShortcutLearn.onKey(e)) return true;
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        ShortcutLearn.onMotion(e);
        return super.dispatchTouchEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        ShortcutLearn.onMotion(e);
        return super.dispatchGenericMotionEvent(e);
    }
}
