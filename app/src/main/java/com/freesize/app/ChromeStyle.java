package com.freesize.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Shared native capsule styling, confined to workspace and window chrome. No blur or extra rendering. */
final class ChromeStyle {
    static View button(Context c,int resource,int size,boolean danger) {
        LinearLayout button=new LinearLayout(c);
        button.setGravity(Gravity.CENTER);
        float radius=size/2f;
        StateListDrawable backgrounds=new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled},Ui.shape(c,radius,0,0,0));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                Ui.shape(c,radius,danger?0x45FF756E:0x42FFFFFF,0,0));
        backgrounds.addState(new int[]{android.R.attr.state_focused},
                Ui.shape(c,radius,danger?0x2CFF756E:0x24FFFFFF,0xDDFFFFFF,1.5f));
        backgrounds.addState(new int[]{android.R.attr.state_hovered},
                Ui.shape(c,radius,danger?0x2CFF756E:0x24FFFFFF,danger?0x55FF8F86:0x38FFFFFF,1));
        backgrounds.addState(new int[]{},Ui.shape(c,radius,0,0,0));
        button.setBackground(backgrounds);
        button.setFocusable(true);
        button.setClickable(true);
        ImageView icon=Ui.icon(c,resource,Ui.TEXT,22);
        icon.setDuplicateParentStateEnabled(true);
        if(danger)icon.setImageTintList(new ColorStateList(new int[][]{
                {android.R.attr.state_pressed},{android.R.attr.state_hovered},{android.R.attr.state_focused},{}},
                new int[]{Ui.DANGER,Ui.DANGER,Ui.DANGER,Ui.TEXT}));
        button.addView(icon);
        return button;
    }

    static View separator(LinearLayout row,int gap) {
        Context c=row.getContext();
        View line=new View(c);
        line.setBackgroundColor(0x36FFFFFF);
        line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        line.setFocusable(false);
        line.setClickable(false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                Math.max(1,Ui.dp(c,ChromeMetrics.SEPARATOR)),Ui.dp(c,ChromeMetrics.SEPARATOR_HEIGHT));
        lp.leftMargin=gap;
        row.addView(line,lp);
        return line;
    }
}
