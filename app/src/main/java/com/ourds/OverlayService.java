package com.ourds;

import android.app.AppOpsManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * Draws the Verimli bars over the map app: a top window and a bottom window, each only as big as
 * its bar, so the rest of the map stays touchable.
 */
public class OverlayService extends Service {
    static volatile boolean ourFront;   // an OurDS screen is in front: it draws its own bars
    static volatile String fg = "";
    WindowManager wm;
    Bars bars;
    boolean shown;
    final Handler h = new Handler(Looper.getMainLooper());

    public static boolean can(Context c) { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c); }

    public static void start(Context c) {
        if (!can(c)) return;
        try { c.startService(new Intent(c, OverlayService.class)); } catch (Throwable t) { Log.w("overlay start " + t); }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        Ui.init(this);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        bars = new Bars(this, DayNight.night(this));
        h.post(tick);
    }

    @Override public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }

    final Runnable tick = new Runnable() { public void run() {
        try {
            boolean want = !ourFront && mapInFront();
            if (want != shown) { if (want) show(); else hide(); }
            if (shown) { bars.setNight(DayNight.night(OverlayService.this)); bars.refresh(); }
        } catch (Throwable t) { Log.w("overlay tick " + t); }
        h.postDelayed(this, 1000);
    } };

    /** With usage access: only over the map app. Without it: whenever OurDS is not in front. */
    boolean mapInFront() {
        if (!usageAccess(this)) return true;
        try {
            UsageStatsManager u = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            UsageEvents ev = u.queryEvents(now - 15000, now);
            UsageEvents.Event e = new UsageEvents.Event();
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) fg = e.getPackageName();
            }
        } catch (Throwable ignored) { }
        String m = Actions.mapPkg(this);
        return m != null && m.equals(fg);
    }

    public static boolean usageAccess(Context c) {
        try {
            AppOpsManager a = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }

    WindowManager.LayoutParams lp(int gravity, int height) {
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, height, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        p.x = 0;
        p.y = Ui.px(12);
        p.horizontalMargin = 0;
        return p;
    }

    void show() {
        try {
            wrap(bars.topWin);
            wrap(bars.bottomWin);
            wm.addView(bars.topWin, lp(Gravity.TOP, Ui.px(64)));
            wm.addView(bars.bottomWin, lp(Gravity.BOTTOM, Ui.px(58 + 10 + 76)));
            shown = true;
        } catch (Throwable e) { Log.w("overlay show " + e); hide(); }
    }

    void wrap(View v) { if (v.getParent() != null) ((android.view.ViewGroup) v.getParent()).removeView(v); }

    void hide() {
        try { if (bars.topWin.isAttachedToWindow()) wm.removeView(bars.topWin); } catch (Throwable ignored) { }
        try { if (bars.bottomWin.isAttachedToWindow()) wm.removeView(bars.bottomWin); } catch (Throwable ignored) { }
        shown = false;
    }

    @Override public void onDestroy() { h.removeCallbacksAndMessages(null); hide(); super.onDestroy(); }
}
