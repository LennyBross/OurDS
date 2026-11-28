package com.ourds;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Home: with everything set up it hands the screen to the map app (the bars follow as an overlay);
 * otherwise it shows the steps that are still missing.
 */
public class HomeActivity extends Activity {
    Bars bars;
    LinearLayout center;
    FrameLayout root;
    final Handler h = new Handler(Looper.getMainLooper());
    long lastMapAt;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        immersive();
        root = new FrameLayout(this);
        bars = new Bars(this, DayNight.night(this));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, Ui.px(64), Gravity.TOP);
        tp.topMargin = Ui.px(12);
        root.addView(bars.topWin, tp);
        center = Ui.col(this);
        center.setGravity(Gravity.CENTER);
        root.addView(center, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        bp.bottomMargin = Ui.px(12);
        root.addView(bars.bottomWin, bp);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    void immersive() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { App.startAll(this); fill(); }

    @Override protected void onResume() {
        super.onResume();
        OverlayService.ourFront = true;
        immersive();
        App.startAll(this);
        fill();
        h.post(tick);
        // Home = the map: hand over to it, unless it just closed (then stay, so it cannot loop).
        if (ready() && P.b(this, P.AUTO_MAP, true) && Actions.mapPkg(this) != null && System.currentTimeMillis() - lastMapAt > 4000) {
            h.postDelayed(new Runnable() { public void run() {
                if (isFinishing()) return;
                lastMapAt = System.currentTimeMillis();
                OverlayService.ourFront = false;
                Actions.openMap(HomeActivity.this);
            } }, 600);
        }
    }

    @Override protected void onPause() { super.onPause(); OverlayService.ourFront = false; h.removeCallbacks(tick); }

    @Override public void onBackPressed() { /* home screen: nothing behind it */ }

    final Runnable tick = new Runnable() { public void run() {
        bars.setNight(DayNight.night(HomeActivity.this));
        root.setBackground(bg(DayNight.night(HomeActivity.this)));
        bars.refresh();
        h.postDelayed(this, 1000);
    } };

    static GradientDrawable bg(boolean night) {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, night ? new int[]{0xFF141A22, 0xFF06080C} : new int[]{0xFFF2F4F7, 0xFFDDE2E8});
    }

    boolean ready() { return OverlayService.can(this) && Media.access(this); }

    /** Middle of the screen: the logo, and the setup steps still to do. */
    void fill() {
        center.removeAllViews();
        boolean night = DayNight.night(this);
        Pal pal = Pal.of(night);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_full);
        center.addView(logo, Ui.lp(Ui.px(230), Ui.px(230)));
        if (ready() && Actions.mapPkg(this) != null) {
            center.addView(btn("Haritayı aç", pal, new Runnable() { public void run() { lastMapAt = System.currentTimeMillis(); OverlayService.ourFront = false; Actions.openMap(HomeActivity.this); } }));
            return;
        }
        TextView t = Ui.text(this, "Kurulum: birkaç izin gerekiyor", 20, pal.text, true);
        center.addView(t);
        if (!OverlayService.can(this)) center.addView(btn("1 · Haritanın üstünde gösterme izni", pal, new Runnable() { public void run() {
            go(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } }));
        if (!Media.access(this)) center.addView(btn("2 · Bildirim erişimi (müzik bilgisi)", pal, new Runnable() { public void run() {
            go(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } }));
        if (!OverlayService.usageAccess(this)) center.addView(btn("3 · Kullanım erişimi (barlar sadece haritada)", pal, new Runnable() { public void run() {
            go(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); } }));
        if (Actions.mapPkg(this) == null) center.addView(Ui.text(this, "Google Maps ya da Waze yüklü değil", 16, pal.warn, false));
    }

    void go(Intent i) { try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable t) { Log.w("ayar " + t); } }

    View btn(String s, Pal pal, final Runnable r) {
        TextView b = Ui.text(this, s, 18, pal.text, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.px(26), Ui.px(16), Ui.px(26), Ui.px(16));
        b.setBackground(Ui.round(pal.glass, 14, pal.glassLine));
        LinearLayout.LayoutParams l = Ui.lp(Ui.px(460), -2);
        l.topMargin = Ui.px(12);
        b.setLayoutParams(l);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        Ui.press(b);
        return b;
    }
}
