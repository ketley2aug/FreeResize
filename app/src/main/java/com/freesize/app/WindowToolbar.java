package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupMenu;

/** Native, non-animated window controls. Hidden chrome has no touch or hover hit region. */
final class WindowToolbar extends LinearLayout {
    static final int MOVE=0, BACK=1, REPLACE=2, RESTART=3, SETTINGS=4, MAXIMIZE=5, UNDO=6, CLOSE=7;
    private static final int[] ICONS = {R.drawable.ic_visual_move, R.drawable.ic_visual_arrow_left,
        R.drawable.ic_visual_replace, R.drawable.ic_visual_reload, R.drawable.ic_visual_sliders,
        R.drawable.ic_visual_outward, R.drawable.ic_visual_undo, R.drawable.ic_visual_cross};
    private static final String[] LABELS = {"Move window", "Back", "Switch app", "Restart app",
        "Window settings", "Maximize", "Undo window move", "Close app"};

    interface Listener {
        void action(int action);
        boolean move(MotionEvent event);
        void popupVisibility(boolean open);
    }

    private final View[] buttons = new View[LABELS.length];
    private final View more;
    private final View[] separators=new View[2];
    private final Listener listener;
    private final int itemSize, outerPad, gap, separatorWidth;
    WindowChromeGeometry.Anchor anchor;
    private boolean restore, undo, compact;

    WindowToolbar(Context context, Listener listener) {
        super(context);
        this.listener=listener;
        itemSize=Ui.dp(context,ChromeMetrics.WINDOW_ITEM);
        outerPad=Ui.dp(context,ChromeMetrics.WINDOW_PAD);
        gap=Ui.dp(context,ChromeMetrics.WINDOW_GAP);
        separatorWidth=Math.max(1,Ui.dp(context,ChromeMetrics.SEPARATOR));
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setBackground(Ui.glass(context,ChromeMetrics.WINDOW_ITEM/2f+ChromeMetrics.WINDOW_PAD));
        setPadding(outerPad,outerPad,outerPad,outerPad);
        // Keep ordinary keyboard events routed to the hosted app; D-pad/touch may use the
        // existing fully focusable control panel (shortcut or long-press black area).
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setVisibility(GONE);
        for(int i=0;i<buttons.length;i++) {
            final int action=i;
            if(i==BACK)separators[0]=ChromeStyle.separator(this,gap);
            if(i==CLOSE)separators[1]=ChromeStyle.separator(this,gap);
            View v=ChromeStyle.button(context,ICONS[i],ChromeMetrics.WINDOW_ITEM,i==CLOSE);
            v.setFocusable(false);
            v.setClickable(true);
            v.setContentDescription(LABELS[i]);
            v.setTooltipText(LABELS[i]);
            v.setOnClickListener(view->listener.action(action));
            if(action==MOVE)v.setOnTouchListener((view,event)->listener.move(event));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(itemSize,itemSize);
            if(i>0)lp.leftMargin=gap;
            addView(v,lp);
            buttons[i]=v;
        }
        more=ChromeStyle.button(context,R.drawable.ic_visual_more,ChromeMetrics.WINDOW_ITEM,false);
        more.setTooltipText("Window controls");
        more.setContentDescription("Window controls");
        more.setFocusable(false);
        more.setClickable(true);
        more.setVisibility(GONE);
        more.setOnClickListener(v->showMore());
        addView(more,new LinearLayout.LayoutParams(itemSize,itemSize));
    }

    int normalWidth(){return ChromeMetrics.width(buttons.length,separators.length,itemSize,outerPad,gap,separatorWidth);}
    int compactWidth(){return itemSize+outerPad*2;}
    int toolbarHeight(){return itemSize+outerPad*2;}

    void update(boolean maximized, boolean canUndo, boolean small) {
        if(restore!=maximized) {
            restore=maximized;
            Ui.changeIcon(buttons[MAXIMIZE],restore?R.drawable.ic_visual_collapse:ICONS[MAXIMIZE]);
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
            for(View s:separators)s.setVisibility(compact?GONE:VISIBLE);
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
