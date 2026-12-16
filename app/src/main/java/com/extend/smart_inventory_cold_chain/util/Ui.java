package com.extend.smart_inventory_cold_chain.util;

import com.extend.smart_inventory_cold_chain.R;

import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import androidx.core.view.*;

import java.util.*;

public class Ui {
    public static final int INK=0xff271924,MUTED=0xff705f69,WINE=0xff681934,RED=0xff981c40,SOFT=0xfff5e6eb,WHITE=-1,
        AMBER=0xff884900,CREAM=0xfffff1d6,GREEN=0xff166449,MINT=0xffe4f5ed;
    public static int dp(View v,int n){return Math.round(v.getResources().getDisplayMetrics().density*n);}
    public static void insets(View v){
        ViewCompat.setOnApplyWindowInsetsListener(v,(view,i)->{
            androidx.core.graphics.Insets s=i.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime()|WindowInsetsCompat.Type.displayCutout());
            view.setPadding(s.left,s.top,s.right,s.bottom);return i;
        });
        ViewCompat.requestApplyInsets(v);
    }
    public static void pad(View v,int x,int y){v.setPadding(dp(v,x),dp(v,y),dp(v,x),dp(v,y));}
    public static void bg(View v,int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(v,radius));v.setBackground(d);
    }
    public static void attach(LinearLayout p,View v,int margin){
        boolean row=p.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(row?0:-1,-2,row?1:0);
        if(row&&p.getChildCount()>0)l.leftMargin=dp(v,9);
        l.topMargin=dp(v,margin);p.addView(v,l);
    }
    public static LinearLayout line(LinearLayout p,boolean row,int gap){
        LinearLayout l=new LinearLayout(p.getContext());l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        attach(p,l,gap);return l;
    }
    public static LinearLayout panel(LinearLayout p){
        LinearLayout l=(LinearLayout)LayoutInflater.from(p.getContext()).inflate(R.layout.panel,p,false);
        p.addView(l);return l;
    }
    public static TextView text(LinearLayout p,String value,int size,int color,boolean bold,int gap){
        TextView t=new TextView(p.getContext());t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        attach(p,t,gap);return t;
    }
    public static TextView hint(LinearLayout p,String s){return text(p,s,13,MUTED,false,6);}
    public static TextView heading(LinearLayout p,String s){return text(p,s,16,INK,true,16);}
    public static TextView title(LinearLayout p,String s){TextView t=text(p,s,30,INK,true,9);t.setLetterSpacing(-.035f);return t;}
    public static TextView button(LinearLayout p,String label,boolean dark,Runnable action){
        TextView t=text(p,label,14,dark?WHITE:WINE,true,12);
        t.setBackgroundResource(dark?R.drawable.primary:R.drawable.field);pad(t,9,10);
        t.setMinHeight(dp(t,48));t.setGravity(Gravity.CENTER);t.setFocusable(true);
        t.setOnClickListener(v->action.run());return t;
    }
    public static TextView icon(LinearLayout p,int res,String desc,Runnable action){
        TextView t=button(p,"",false,action);t.setContentDescription(desc);pad(t,14,14);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(res,0,0,0);
        LinearLayout.LayoutParams l=(LinearLayout.LayoutParams)t.getLayoutParams();l.width=dp(t,48);l.weight=0;l.topMargin=0;return t;
    }
    public static EditText field(LinearLayout p,String label,String value,String placeholder,int type){
        TextView l=label.isEmpty()?null:text(p,label,13,INK,true,15);
        EditText e=(EditText)LayoutInflater.from(p.getContext()).inflate(R.layout.entry,p,false);
        e.setId(View.generateViewId());if(l!=null)l.setLabelFor(e.getId());
        e.setInputType(type);e.setText(value);e.setHint(placeholder);p.addView(e);return e;
    }
    public static String val(EditText e){return e.getText().toString().trim();}
    public static String time(long ms){return android.text.format.DateFormat.format("HH.mm.ss",ms).toString();}
    public static String date(long ms){return new java.text.SimpleDateFormat("d MMM yyyy · HH.mm",new Locale("id","ID")).format(ms);}
    public static String timer(long ms){long sec=Math.max(0,ms/1000);return String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60);}
    public static void toast(Context c,String message){Toast.makeText(c,message,Toast.LENGTH_SHORT).show();}
    public static TextView note(LinearLayout p,String s,int fg,int color,Runnable action){
        TextView t=text(p,s,13,fg,true,12);bg(t,color,15);pad(t,14,14);
        if(action!=null){t.setFocusable(true);t.setOnClickListener(v->action.run());}return t;
    }
    public static void choice(LinearLayout p,String[] options,int selected,java.util.function.IntConsumer choose){
        LinearLayout l=line(p,true,13);l.setBackgroundResource(R.drawable.soft);pad(l,4,4);
        for(int i=0;i<options.length;i++){
            int index=i;
            TextView t=button(l,options[i],false,()->choose.accept(index));t.setTextSize(13);
            ((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=0;
            t.setBackgroundResource(i==selected?R.drawable.white:0);t.setSelected(i==selected);
            t.setTextColor(i==selected?WINE:MUTED);
        }
    }
}

