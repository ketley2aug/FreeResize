package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

/** Native, non-animated window controls. Hidden chrome has no touch or hover hit region. */
final class WindowToolbar extends LinearLayout {
    static final int MOVE=0, BACK=1, REPLACE=2, RESTART=3, SETTINGS=4, MAXIMIZE=5, UNDO=6, CLOSE=7;
    private static final int[] ICONS = {R.drawable.ic_position, R.drawable.ic_back, R.drawable.ic_presets,
        R.drawable.ic_restart, R.drawable.ic_tune, R.drawable.ic_scale, 0, R.drawable.ic_close};
    private static final String[] LABELS = {"Move window", "Back", "Switch app", "Restart app",
        "Window settings", "Maximize", "Undo window move", "Close app"};

    interface Listener {
        void action(int action);
        boolean move(MotionEvent event);
        void popupVisibility(boolean open);
    }

    private final View[] buttons = new View[LABELS.length];
    private final TextView more;
    private final Listener listener;
    private final int itemSize, outerPad;
    WindowChromeGeometry.Anchor anchor;
    private boolean restore, undo, compact;

    WindowToolbar(Context context, Listener listener) {
        super(context);
        this.listener=listener;
        itemSize=Ui.dp(context,34);
        outerPad=Ui.dp(context,3);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setPadding(outerPad,outerPad,outerPad,outerPad);
        setBackground(Ui.glass(context, Ui.R_CARD));
        // Keep ordinary keyboard events routed to the hosted app; D-pad/touch may use the
        // existing fully focusable control panel (shortcut or long-press black area).
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setVisibility(GONE);
        for(int i=0;i<buttons.length;i++) {
            final int action=i;
            View v;
            if(ICONS[i]==0) {
                TextView symbol=Ui.text(context,20,Ui.TEXT,true);
                symbol.setText("↶"); symbol.setGravity(Gravity.CENTER);
                symbol.setBackground(Ui.control(context,12,false,0)); v=symbol;
            } else v=Ui.iconButton(context,ICONS[i]);
            v.setFocusable(false);
            v.setClickable(true);
            v.setContentDescription(LABELS[i]);
            v.setTooltipText(LABELS[i]);
            v.setOnClickListener(view->listener.action(action));
            if(action==MOVE)v.setOnTouchListener((view,event)->listener.move(event));
            addView(v,new LinearLayout.LayoutParams(itemSize,itemSize));
            buttons[i]=v;
        }
        more=Ui.text(context,20,Ui.TEXT,true);
        more.setText("⋯");
        more.setGravity(Gravity.CENTER);
        more.setBackground(Ui.control(context,12,false,0));
        more.setTooltipText("Window controls");
        more.setContentDescription("Window controls");
        more.setFocusable(false);
        more.setClickable(true);
        more.setVisibility(GONE);
        more.setOnClickListener(v->showMore());
        addView(more,new LinearLayout.LayoutParams(itemSize,itemSize));
    }

    int normalWidth(){return itemSize*buttons.length+outerPad*2;}
    int compactWidth(){return itemSize+outerPad*2;}
    int toolbarHeight(){return itemSize+outerPad*2;}

    void update(boolean maximized, boolean canUndo, boolean small) {
        if(restore!=maximized) {
            restore=maximized;
            String label=restore?"Restore window":"Maximize";
            buttons[MAXIMIZE].setContentDescription(label);
            buttons[MAXIMIZE].setTooltipText(label);
        }
        if(undo!=canUndo || buttons[UNDO].isEnabled()!=canUndo) {
            undo=canUndo;
            buttons[UNDO].setEnabled(undo);
            buttons[UNDO].setAlpha(undo?1f:.32f);
        }
        if(compact!=small) {
            compact=small;
            for(View b:buttons)b.setVisibility(compact?GONE:VISIBLE);
            more.setVisibility(compact?VISIBLE:GONE);
        }
    }

    private void showMore() {
        PopupMenu popup=new PopupMenu(getContext(),more);
        for(int i=0;i<LABELS.length;i++) {
            if(i==UNDO && !undo)continue;
            popup.getMenu().add(0,i,i,i==MAXIMIZE && restore?"Restore window":LABELS[i]);
        }
        popup.setOnMenuItemClickListener(item->{listener.action(item.getItemId());return true;});
        popup.setOnDismissListener(menu->listener.popupVisibility(false));
        listener.popupVisibility(true);
        popup.show();
    }
}
