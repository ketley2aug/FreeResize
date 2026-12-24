package com.freesize.app;

import android.app.Activity;
import android.app.Dialog;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Two columns keep the controls within a short viewport. */
final class WorkspaceDialog {
    interface Choice {void pick(int index);}
    static void show(Activity a,String title,String[] labels,int danger,Choice choice){
        Dialog d=new Dialog(a,R.style.FreeSizeDialog);
        LinearLayout box=new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.glass(a,Ui.R_PANEL));
        int pad=Ui.dp(a,16);
        box.setPadding(pad,pad,pad,pad);
        box.addView(Ui.title(a,title));
        LinearLayout body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(a);
        scroll.addView(body);
        box.addView(scroll);
        int width=a.getWindowManager().getCurrentWindowMetrics().getBounds().width()-2*pad;
        int cols=labels.length>6 && width>=Ui.dp(a,460)?2:1;
        for(int i=0;i<labels.length;i+=cols){
            LinearLayout row=new LinearLayout(a);
            for(int j=i;j<Math.min(i+cols,labels.length);j++){
                final int index=j;
                View button=Ui.button(a,labels[j],0,j==danger);
                button.setOnClickListener(v->{d.dismiss();choice.pick(index);});
                row.addView(button,Ui.weight(a,1,3));
            }
            LinearLayout.LayoutParams lp=Ui.fill();
            lp.topMargin=Ui.dp(a,6);
            body.addView(row,lp);
        }
        d.setContentView(box);
        d.getWindow().setLayout(Math.min(width,Ui.dp(a,cols==1?360:560)),-2);
        Ui.showDialog(a, d);
    }
}
