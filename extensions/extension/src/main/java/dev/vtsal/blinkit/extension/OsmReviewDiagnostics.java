package dev.vtsal.blinkit.extension;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Locale;

/** Temporary, local-only structural diagnostics. Never records UI text,
 * coordinates, payloads, URLs, IDs of users or orders, or exception messages.
 * Only the exact public review heading is compared in memory. */
public final class OsmReviewDiagnostics {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> active=new WeakReference<>(null);
    private static TextView panel, trigger;
    private static boolean manual;
    private static boolean installed;
    private static final Runnable TICK=new Runnable(){
        public void run(){
            Activity a=active.get();
            if(a==null||a.isFinishing()||a.isDestroyed()){removeAll();return;}
            try{scan(a);}catch(RuntimeException|LinkageError ignored){removePanel();}
            if(manual&&panel!=null)MAIN.postDelayed(this,1200);
        }
    };
    private OsmReviewDiagnostics(){}
    public static void install(Application app){
        if(installed)return;installed=true;
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
            public void onActivityCreated(Activity a,Bundle b){}
            public void onActivityStarted(Activity a){}
            public void onActivityResumed(Activity a){MAIN.removeCallbacks(TICK);removeAll();active=new WeakReference<>(a);if("com.blinkit.quickdelivery.ui.screens.address.map.views.AddressMapCwActivity".equals(a.getClass().getName()))showFor(a.getWindow().getDecorView());}
            public void onActivityPaused(Activity a){if(active.get()==a){MAIN.removeCallbacks(TICK);removeAll();active.clear();}}
            public void onActivityStopped(Activity a){}
            public void onActivitySaveInstanceState(Activity a,Bundle b){}
            public void onActivityDestroyed(Activity a){if(active.get()==a){MAIN.removeCallbacks(TICK);removeAll();active.clear();}}
        });
    }
    // Called only from an attached address map, not during home startup.
    // No recurring global hierarchy traversal when the trace is closed.
    public static void showFor(View view){
        Activity a=active.get();
        if(a==null||a.isFinishing()||a.isDestroyed()||!view.isAttachedToWindow())return;
        View root=a.getWindow().getDecorView();
        if(view.getRootView()!=root||!(root instanceof FrameLayout))return;
        ensureTrigger(a,(FrameLayout)root);
    }
    private static void removePanel(){if(panel!=null){if(panel.getParent() instanceof ViewGroup)((ViewGroup)panel.getParent()).removeView(panel);panel=null;}}
    private static void removeAll(){
        removePanel();
        if(trigger!=null){if(trigger.getParent() instanceof ViewGroup)((ViewGroup)trigger.getParent()).removeView(trigger);trigger=null;}
        manual=false;
    }
    private static void ensureTrigger(Activity a,FrameLayout root){
        if(trigger!=null&&trigger.getParent()==root)return;
        if(trigger!=null&&trigger.getParent() instanceof ViewGroup)((ViewGroup)trigger.getParent()).removeView(trigger);
        trigger=new TextView(a);trigger.setText("OSM trace");trigger.setTextColor(Color.WHITE);
        trigger.setTextSize(11);trigger.setPadding(12,8,12,8);trigger.setBackgroundColor(0xDD2E4057);
        trigger.setElevation(101*a.getResources().getDisplayMetrics().density);
        trigger.setOnClickListener(v->{manual=!manual;MAIN.removeCallbacks(TICK);if(!manual)removePanel();else {scan(a);if(panel!=null)MAIN.postDelayed(TICK,1200);}});
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        lp.topMargin=(int)(56*a.getResources().getDisplayMetrics().density);
        root.addView(trigger,lp);
    }
    private static boolean heading(View v){
        if(v==panel||v==trigger)return false;
        if(v instanceof TextView){
            CharSequence t=((TextView)v).getText();
            if(t!=null&&"Review your delivery pin".equalsIgnoreCase(t.toString().trim()))return true;
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(heading(g.getChildAt(i)))return true;}
        return false;
    }
    private static String type(View v){String n=v.getClass().getName();return n.substring(n.lastIndexOf('.')+1);}
    private static String id(View v){
        if(v.getId()==View.NO_ID)return "-";
        try{return v.getResources().getResourceEntryName(v.getId());}catch(Exception ignored){return "-";}
    }
    private static String info(View v){
        String color="";
        if(v.getBackground() instanceof ColorDrawable)color=String.format(Locale.ROOT," #%06X",((ColorDrawable)v.getBackground()).getColor()&0xffffff);
        return type(v)+"/"+id(v)+" "+v.getVisibility()+" a"+Math.round(v.getAlpha()*100)+color;
    }
    private static void collect(View v,ArrayList<String> hits,ArrayList<String> center,int x,int y,int depth){
        if(v==panel||v==trigger||depth>60)return;
        Rect rect=new Rect();
        if(!v.getGlobalVisibleRect(rect))return;
        String name=type(v),rid=id(v),lower=(name+" "+rid).toLowerCase(Locale.ROOT);
        boolean relevant=lower.contains("map")||lower.contains("shimmer")||lower.contains("pin")||lower.contains("webview")||lower.contains("surfaceview")||lower.contains("textureview");
        if(relevant&&hits.size()<12)hits.add(info(v));
        if(rect.contains(x,y)&&center.size()<30)center.add(depth+" "+info(v));
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),hits,center,x,y,depth+1);}
    }
    private static boolean containsAddressMap(View v,int depth){
        if(depth>40||!v.isShown())return false;
        String type=v.getClass().getName();
        if(type.equals("com.blinkit.commons.ui.ui.customviews.AddressMapView"))return true;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)if(containsAddressMap(g.getChildAt(i),depth+1))return true;
        }
        return false;
    }
    private static void scan(Activity a){
        View root=a.getWindow().getDecorView();
        if(!(root instanceof FrameLayout)){removeAll();return;}
        if(trigger==null){removeAll();return;}
        ensureTrigger(a,(FrameLayout)root);
        if(!manual){removePanel();return;}
        int[] pos=new int[2];root.getLocationOnScreen(pos);
        ArrayList<String> hits=new ArrayList<>(),center=new ArrayList<>();
        collect(root,hits,center,pos[0]+root.getWidth()/2,pos[1]+root.getHeight()*2/5,0);
        StringBuilder report=new StringBuilder("OSM REVIEW TRACE 23\n").append(a.getClass().getSimpleName()).append('\n');
        report.append(OsmMapBridge.reviewTrace()).append("\nMap views: ").append(hits.size()).append('\n');
        for(String h:hits)report.append(h).append('\n');
        report.append("Center stack:\n");
        for(int i=Math.max(0,center.size()-6);i<center.size();i++)report.append(center.get(i)).append('\n');
        if(panel==null){
            panel=new TextView(a);panel.setTextColor(Color.WHITE);panel.setTextSize(10);
            panel.setTypeface(android.graphics.Typeface.MONOSPACE);panel.setBackgroundColor(0xF01B2029);
            panel.setPadding(12,8,12,8);panel.setElevation(100*a.getResources().getDisplayMetrics().density);
            panel.setClickable(false);panel.setFocusable(false);
            panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);
            ((FrameLayout)root).addView(panel,lp);
        }
        String next=report.toString();if(!next.contentEquals(panel.getText()))panel.setText(next);
        panel.bringToFront();if(trigger!=null)trigger.bringToFront();
    }
}
