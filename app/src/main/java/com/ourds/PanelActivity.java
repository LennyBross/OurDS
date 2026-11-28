package com.ourds;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Müzik, Araç, Ayarlar and Uygulamalar: plain full-screen pages with large touch targets. */
public class PanelActivity extends Activity {
    String which = "settings";
    Pal pal;
    LinearLayout body;
    FrameLayout root;
    final Handler h = new Handler(Looper.getMainLooper());
    Runnable live;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        which = getIntent().getStringExtra("p") == null ? "settings" : getIntent().getStringExtra("p");
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getStringExtra("p") != null) which = i.getStringExtra("p");
    }

    @Override protected void onResume() {
        super.onResume();
        OverlayService.ourFront = true;
        build();
    }

    @Override protected void onPause() { super.onPause(); OverlayService.ourFront = false; h.removeCallbacksAndMessages(null); }

    void build() {
        pal = Pal.of(DayNight.night(this));
        root = new FrameLayout(this);
        root.setBackground(HomeActivity.bg(pal.night));
        LinearLayout page = Ui.col(this);
        page.setPadding(Ui.px(24), Ui.px(18), Ui.px(24), Ui.px(18));
        LinearLayout head = Ui.row(this);
        ImageView back = Ui.icon(this, R.drawable.ic_back, pal.text, 40);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        head.addView(back);
        head.addView(Ui.gap(this, 12));
        String title = "eq".equals(which) ? "Ses · EQ" : "music".equals(which) ? "Müzik" : "car".equals(which) ? "Araç" : "apps".equals(which) ? "Uygulamalar" : "Ayarlar";
        head.addView(Ui.text(this, title, 28, pal.text, true));
        page.addView(head);
        ScrollView sv = new ScrollView(this);
        body = Ui.col(this);
        body.setPadding(0, Ui.px(14), 0, Ui.px(20));
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(page);
        setContentView(root);
        h.removeCallbacksAndMessages(null);
        live = null;
        switch (which) {
            case "music": music(); break;
            case "car": car(); break;
            case "apps": apps(); break;
            case "eq": eq(); break;
            default: settings();
        }
        if (live != null) h.post(new Runnable() { public void run() { live.run(); h.postDelayed(this, 1000); } });
    }

    // ---- shared pieces ------------------------------------------------------------------------

    TextView section(String s) {
        TextView t = Ui.text(this, s.toUpperCase(new Locale("tr")), 13, pal.dim, true);
        t.setPadding(Ui.px(6), Ui.px(18), 0, Ui.px(8));
        body.addView(t);
        return t;
    }

    /** A card row: label on the left, value on the right; tap runs the action. */
    TextView item(String label, String value, final Runnable onTap) {
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.px(20), Ui.px(16), Ui.px(20), Ui.px(16));
        r.setBackground(Ui.round(pal.glass, 14, pal.glassLine));
        TextView l = Ui.text(this, label, 18, pal.text, false);
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = Ui.text(this, value, 18, onTap != null ? pal.accent : pal.text, true);
        r.addView(v);
        LinearLayout.LayoutParams p = Ui.lp(-1, -2);
        p.bottomMargin = Ui.px(8);
        body.addView(r, p);
        if (onTap != null) { r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { onTap.run(); } }); Ui.press(r); }
        return v;
    }

    void ask(String title, String now, final boolean number, final Answer a) {
        final EditText e = new EditText(this);
        e.setText(now);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this).setTitle(title).setView(e)
                .setPositiveButton("Kaydet", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { a.got(e.getText().toString().trim()); build(); } })
                .setNegativeButton("Vazgeç", null).show();
    }

    interface Answer { void got(String s); }

    static double num(String s) { try { return Double.parseDouble(s.replace(".", "").replace(",", ".")); } catch (Exception e) { return -1; } }

    static String km(double v) { return v < 0 || Double.isNaN(v) ? "--" : String.format(new Locale("tr"), "%,d km", Math.round(v)); }

    // ---- Müzik --------------------------------------------------------------------------------

    void music() {
        final TextView src = Ui.text(this, "", 16, pal.dim, true);
        final TextView title = Ui.text(this, "", 40, pal.text, true);
        final TextView artist = Ui.text(this, "", 24, pal.dim, false);
        final TextView time = Ui.text(this, "", 18, pal.dim, false);
        body.addView(src);
        LinearLayout.LayoutParams tl = Ui.lp(-1, -2);
        tl.topMargin = Ui.px(10);
        body.addView(title, tl);
        body.addView(artist);
        body.addView(time);
        LinearLayout ctl = Ui.row(this);
        ctl.setPadding(0, Ui.px(18), 0, Ui.px(10));
        final ImageView pp = big(ctl, R.drawable.ic_play, new Runnable() { public void run() { Media.playPause(); } });
        ctl.removeAllViews();
        big(ctl, R.drawable.ic_prev, new Runnable() { public void run() { Media.prev(); } });
        ctl.addView(pp);
        big(ctl, R.drawable.ic_next, new Runnable() { public void run() { Media.next(); } });
        body.addView(ctl);
        live = new Runnable() { public void run() {
            boolean any = Media.title.length() > 0;
            src.setText(any ? Media.source : "");
            title.setText(any ? Media.title : (Media.access(PanelActivity.this) ? "Müzik çalmıyor" : "Bildirim erişimi gerekli (Ayarlar)"));
            artist.setText(Media.artist);
            time.setText(Media.duration > 0 ? Media.mmss(Media.pos()) + " / " + Media.mmss(Media.duration) : "");
            pp.setImageResource(Media.playing ? R.drawable.ic_pause : R.drawable.ic_play);
        } };
        item("Ses · EQ", Eq.label(this), new Runnable() { public void run() { which = "eq"; build(); } });
        section("Kaynak aç");
        String[][] src2 = {{"com.spotify.music", "Spotify"}, {"com.google.android.apps.youtube.music", "YT Music"}, {"com.google.android.youtube", "YouTube"},
                {"com.tw.bt", "Telefon (Bluetooth)"}, {"com.tw.music", "USB müzik"}, {"com.tw.radio", "Radyo"}};
        for (final String[] s : src2) if (Actions.installed(this, s[0])) item(s[1], "Aç", new Runnable() { public void run() { Actions.launch(PanelActivity.this, s[0]); } });
    }

    ImageView big(LinearLayout row, int res, final Runnable r) {
        ImageView i = new ImageView(this);
        i.setImageResource(res);
        i.setColorFilter(pal.text);
        int p = Ui.px(22);
        i.setPadding(p, p, p, p);
        i.setBackground(Ui.round(pal.glass, 20, pal.glassLine));
        LinearLayout.LayoutParams l = Ui.lp(Ui.px(96), Ui.px(96));
        l.rightMargin = Ui.px(14);
        row.addView(i, l);
        i.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        Ui.press(i);
        return i;
    }

    // ---- Araç ---------------------------------------------------------------------------------

    void car() {
        section("Kilometre ve menzil");
        final TextView odo = item("Kilometre (gösterge)", km(Car.odo(this)), new Runnable() { public void run() {
            ask("Göstergedeki kilometre", String.valueOf(Math.round(Car.odo(PanelActivity.this))), true, new Answer() { public void got(String s) {
                double v = num(s); if (v > 0) Car.setOdo(PanelActivity.this, v); } }); } });
        final TextView rng = item("Menzil (göstergedekini gir)", km(Car.range(this)), new Runnable() { public void run() {
            ask("Göstergede yazan menzil (km)", "", true, new Answer() { public void got(String s) {
                double v = num(s); if (v >= 0) Car.setRange(PanelActivity.this, v); } }); } });
        section("Bakım");
        final TextView left = item("Bakıma kalan", km(Car.serviceLeft(this)), null);
        item("Sonraki bakım", km(P.d(this, P.SVC_NEXT, -1)), new Runnable() { public void run() {
            ask("Sonraki bakım (km)", String.valueOf(Math.round(P.d(PanelActivity.this, P.SVC_NEXT, 0))), true, new Answer() { public void got(String s) {
                double v = num(s); if (v > 0) P.putD(PanelActivity.this, P.SVC_NEXT, v); } }); } });
        item("Son bakım", km(P.d(this, P.SVC_LAST, -1)) + " · " + P.s(this, P.SVC_DATE, ""), new Runnable() { public void run() {
            ask("Son bakım tarihi (gg.aa.yyyy)", P.s(PanelActivity.this, P.SVC_DATE, ""), false, new Answer() { public void got(String s) {
                P.put(PanelActivity.this, P.SVC_DATE, s); } }); } });
        item("Yapılanlar", P.s(this, P.SVC_ITEMS, ""), new Runnable() { public void run() {
            ask("Son bakımda yapılanlar", P.s(PanelActivity.this, P.SVC_ITEMS, ""), false, new Answer() { public void got(String s) {
                P.put(PanelActivity.this, P.SVC_ITEMS, s); } }); } });
        item("Bakım yapıldı (şimdi)", "Kaydet", new Runnable() { public void run() {
            double o = Car.odo(PanelActivity.this);
            P.putD(PanelActivity.this, P.SVC_LAST, o);
            P.putD(PanelActivity.this, P.SVC_NEXT, o + 20000);
            P.put(PanelActivity.this, P.SVC_DATE, new java.text.SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(new java.util.Date()));
            build(); } });
        section("Canlı (OBD)");
        final TextView st = item("OBD", Car.obdState, new Runnable() { public void run() { Obd.restart(PanelActivity.this); } });
        final TextView sp = item("Hız", "--", null);
        final TextView rpm = item("Devir", "--", null);
        final TextView cool = item("Motor sıcaklığı", "--", null);
        final TextView volt = item("Akü", "--", null);
        final TextView fuel = item("Anlık yakıt", "--", null);
        live = new Runnable() { public void run() {
            Locale tr = new Locale("tr");
            odo.setText(km(Car.odo(PanelActivity.this)));
            rng.setText(km(Car.range(PanelActivity.this)));
            left.setText(km(Car.serviceLeft(PanelActivity.this)));
            st.setText(Car.obdState);
            double v = Car.speed();
            sp.setText(v < 0 ? "--" : Math.round(v) + " km/h");
            rpm.setText(Car.rpm < 0 ? "--" : String.valueOf(Math.round(Car.rpm)));
            cool.setText(Double.isNaN(Car.coolant) ? "--" : Math.round(Car.coolant) + " °C");
            volt.setText(Double.isNaN(Car.volt) ? "--" : String.format(tr, "%.1f V", Car.volt));
            double l = Car.l100();
            fuel.setText(l >= 0 ? String.format(tr, "%.1f L/100", l) : Car.fuelRate >= 0 ? String.format(tr, "%.1f L/sa", Car.fuelRate) : "araç vermiyor");
        } };
    }

    // ---- Ayarlar ------------------------------------------------------------------------------

    void settings() {
        section("Harita");
        String m = P.s(this, P.MAP_PKG, Actions.MAPS);
        item("Harita uygulaması", Actions.WAZE.equals(m) ? "Waze" : "Google Maps", new Runnable() { public void run() {
            String cur = P.s(PanelActivity.this, P.MAP_PKG, Actions.MAPS);
            P.put(PanelActivity.this, P.MAP_PKG, Actions.WAZE.equals(cur) ? Actions.MAPS : Actions.WAZE); build(); } });
        item("Ana ekranda haritayı aç", P.b(this, P.AUTO_MAP, true) ? "Açık" : "Kapalı", new Runnable() { public void run() {
            P.put(PanelActivity.this, P.AUTO_MAP, !P.b(PanelActivity.this, P.AUTO_MAP, true)); build(); } });
        section("Görünüm");
        final String mode = P.s(this, P.MODE, "auto");
        item("Gece / gündüz", "day".equals(mode) ? "Gündüz" : "night".equals(mode) ? "Gece" : "Otomatik (güneşe göre)", new Runnable() { public void run() {
            P.put(PanelActivity.this, P.MODE, "auto".equals(mode) ? "day" : "day".equals(mode) ? "night" : "auto"); build(); } });
        item("Sade mod", P.b(this, "sade", false) ? "Açık" : "Kapalı", new Runnable() { public void run() {
            P.put(PanelActivity.this, "sade", !P.b(PanelActivity.this, "sade", false)); build(); } });
        item("Ekran ışığı", Bright.can(this) ? Bright.get(this) + "% · dokun: kıs" : "İzin ver", new Runnable() { public void run() {
            if (Bright.can(PanelActivity.this)) Bright.step(PanelActivity.this); else Bright.ask(PanelActivity.this); build(); } });
        item("Ses · EQ", Eq.label(this), new Runnable() { public void run() { which = "eq"; build(); } });
        section("Araç");
        BluetoothDevice d = Obd.device(this);
        item("OBD cihazı", d == null ? "seç" : String.valueOf(d.getName()), new Runnable() { public void run() { pickObd(); } });
        section("İzinler");
        item("Haritanın üstünde gösterme", OverlayService.can(this) ? "Verildi" : "Ver", new Runnable() { public void run() {
            go(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } });
        item("Bildirim erişimi (müzik)", Media.access(this) ? "Verildi" : "Ver", new Runnable() { public void run() {
            go(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } });
        item("Kullanım erişimi (barlar sadece haritada)", OverlayService.usageAccess(this) ? "Verildi" : "Ver", new Runnable() { public void run() {
            go(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); } });
        item("Varsayılan ana ekran", "Seç", new Runnable() { public void run() { go(new Intent(Settings.ACTION_HOME_SETTINGS)); } });
        section("Diğer");
        item("Uygulamalar", "Aç", new Runnable() { public void run() { which = "apps"; build(); } });
        item("Güncelleme", Updater.status, new Runnable() { public void run() { Updater.checkNow(PanelActivity.this, true); build(); } });
        item("Uzaktan destek", P.b(this, P.CONSOLE, false) ? Console.address(this) : "Kapalı", new Runnable() { public void run() {
            boolean on = !P.b(PanelActivity.this, P.CONSOLE, false);
            P.put(PanelActivity.this, P.CONSOLE, on);
            if (on) Console.start(PanelActivity.this); else Console.stop();
            build(); } });
        section("Hakkında");
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_full);
        body.addView(logo, Ui.lp(Ui.px(160), Ui.px(160)));
        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
        body.addView(Ui.text(this, "OurDS " + ver, 16, pal.dim, false));
    }

    void go(Intent i) { try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable t) { Log.w("ayar " + t); } }

    void pickObd() {
        final List<BluetoothDevice> l = new ArrayList<>();
        try { l.addAll(BluetoothAdapter.getDefaultAdapter().getBondedDevices()); } catch (Throwable ignored) { }
        String[] n = new String[l.size()];
        for (int i = 0; i < n.length; i++) n[i] = l.get(i).getName() + "  ·  " + l.get(i).getAddress();
        new AlertDialog.Builder(this).setTitle("Eşleşmiş cihazlar").setItems(n, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) {
                P.put(PanelActivity.this, P.OBD_ADDR, l.get(w).getAddress());
                Obd.restart(PanelActivity.this);
                build();
            } }).setNegativeButton("Vazgeç", null).show();
    }

    // ---- Ses · EQ --------------------------------------------------------------------------------

    void eq() {
        section("Mod");
        String cur = P.s(this, Eq.KEY, "Akıllı");
        for (final String n : Eq.NAMES) {
            item((n.equals("Akıllı") ? "✦ " : "") + n, n.equals(cur) ? "Seçili" : "", new Runnable() { public void run() {
                P.put(PanelActivity.this, Eq.KEY, n); Eq.apply(PanelActivity.this); build(); } });
        }
        section("Durum");
        item("Cihaz", Eq.status, null);
        if (Actions.installed(this, "com.tw.eq")) item("Cihazın kendi EQ'su", "Aç", new Runnable() { public void run() { Actions.launch(PanelActivity.this, "com.tw.eq"); } });
        item("Bantlar", Eq.bandsText(), null);
    }

    // ---- Uygulamalar --------------------------------------------------------------------------

    void apps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> l = pm.queryIntentActivities(i, 0);
        final PackageManager fpm = pm;
        Collections.sort(l, new Comparator<ResolveInfo>() { public int compare(ResolveInfo a, ResolveInfo b) {
            return String.valueOf(a.loadLabel(fpm)).compareToIgnoreCase(String.valueOf(b.loadLabel(fpm))); } });
        GridLayout g = new GridLayout(this);
        g.setColumnCount(6);
        int w = (getResources().getDisplayMetrics().widthPixels - Ui.px(48)) / 6;
        for (final ResolveInfo r : l) {
            if (getPackageName().equals(r.activityInfo.packageName)) continue;
            LinearLayout cell = Ui.col(this);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, Ui.px(12), 0, Ui.px(12));
            ImageView ic = new ImageView(this);
            ic.setImageDrawable(r.loadIcon(pm));
            cell.addView(ic, Ui.lp(Ui.px(64), Ui.px(64)));
            TextView t = Ui.text(this, String.valueOf(r.loadLabel(pm)), 14, pal.text, false);
            t.setGravity(Gravity.CENTER);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tp = Ui.lp(w - Ui.px(10), -2);
            tp.topMargin = Ui.px(6);
            cell.addView(t, tp);
            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Actions.launch(PanelActivity.this, r.activityInfo.packageName); } });
            Ui.press(cell);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = w;
            g.addView(cell, gp);
        }
        body.addView(g);
    }
}
