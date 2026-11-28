package com.ourds;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The "Verimli" layout pieces: the top info bar, the thin media bar and the five-button dock.
 * Used both by the overlay (over Google Maps / Waze) and by the home screen.
 */
public final class Bars {
    final Context c;
    Pal pal;
    public final LinearLayout top, bottom;
    /** Transparent holders with the side margins; these go into windows / layouts. */
    public final FrameLayout topWin, bottomWin;
    LinearLayout header, quick, eta;
    TextView etaT, etaR, modeChip, sadeChip, sunChip;
    boolean sade;
    LinearLayout media, dock;
    TextView clock, date, speed, gear, range, cons, consU, outdoor, coolant, src, track, time;
    ImageView pp;
    View progress, progressBg;
    final ImageView[] dockIcons = new ImageView[5];
    final TextView[] dockLabels = new TextView[5];
    int active = 0;
    static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm", Locale.getDefault());
    static final SimpleDateFormat DAY = new SimpleDateFormat("EEEE\nd MMMM", new Locale("tr"));

    public Bars(Context c, boolean night) {
        this.c = c;
        pal = Pal.of(night);
        top = buildTop();
        bottom = Ui.col(c);
        media = buildMedia();
        dock = buildDock();
        LinearLayout.LayoutParams mp = Ui.lp(-1, Ui.px(56));
        mp.bottomMargin = Ui.px(10);
        bottom.addView(media, mp);
        bottom.addView(dock, Ui.lp(-1, Ui.px(82)));
        topWin = new FrameLayout(c);
        LinearLayout tcol = Ui.col(c);
        header = buildHeader();
        tcol.addView(header, Ui.lp(-1, Ui.px(52)));
        LinearLayout.LayoutParams tp = Ui.lp(-1, Ui.px(62));
        tp.topMargin = Ui.px(8);
        tcol.addView(top, tp);
        eta = buildEta();
        LinearLayout.LayoutParams ep = Ui.lp(-2, Ui.px(48));
        ep.topMargin = Ui.px(12);
        ep.gravity = Gravity.CENTER_HORIZONTAL;
        tcol.addView(eta, ep);
        FrameLayout.LayoutParams tcp = new FrameLayout.LayoutParams(-1, -2);
        tcp.leftMargin = tcp.rightMargin = Ui.px(30);
        topWin.addView(tcol, tcp);
        bottomWin = new FrameLayout(c);
        quick = buildQuick();
        LinearLayout.LayoutParams qp = Ui.lp(-1, Ui.px(36));
        qp.topMargin = Ui.px(10);
        bottom.addView(quick, qp);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, -2);
        bp.leftMargin = bp.rightMargin = Ui.px(30);
        bottomWin.addView(bottom, bp);
        sade = P.b(c, "sade", false);
        paint();
        refresh();
    }

    // ---- building ---------------------------------------------------------------------------

    LinearLayout buildTop() {
        LinearLayout t = Ui.row(c);
        t.setPadding(Ui.px(22), 0, Ui.px(22), 0);
        clock = Ui.text(c, "", 34, 0, true);
        date = Ui.text(c, "", 14, 0, false);
        date.setSingleLine(false);
        date.setLineSpacing(0, 1.1f);
        t.addView(clock);
        t.addView(Ui.gap(c, 12));
        t.addView(date);
        t.addView(sep());
        speed = Ui.text(c, "--", 30, 0, true);
        gear = Ui.text(c, "", 22, 0, true);
        t.addView(speed);
        t.addView(unit("km/h"));
        t.addView(sep());
        ImageView f = Ui.icon(c, R.drawable.ic_fuel, 0, 22);
        f.setTag("icon");
        t.addView(f);
        t.addView(Ui.gap(c, 10));
        range = Ui.text(c, "--", 30, 0, true);
        t.addView(range);
        t.addView(unit("km menzil"));
        t.addView(Ui.gap(c, 22));
        cons = Ui.text(c, "", 30, 0, true);
        consU = unit("L/100");
        t.addView(cons);
        t.addView(consU);
        View fill = new View(c);
        t.addView(fill, new LinearLayout.LayoutParams(0, 1, 1f));
        outdoor = Ui.text(c, "--", 30, 0, true);
        t.addView(outdoor);
        t.addView(unit("dış"));
        t.addView(Ui.gap(c, 22));
        coolant = Ui.text(c, "--", 30, 0, true);
        t.addView(coolant);
        t.addView(unit("motor"));
        return t;
    }

    LinearLayout buildHeader() {
        LinearLayout h = Ui.row(c);
        h.setGravity(Gravity.CENTER);
        android.widget.ImageView em = new android.widget.ImageView(c);
        em.setImageResource(R.drawable.emblem);
        em.setTag("logo");
        h.addView(em, Ui.lp(Ui.px(44), Ui.px(44)));
        TextView t = Ui.text(c, "OurDS", 28, 0, false);
        t.setLetterSpacing(0.18f);
        t.setTag("hdr");
        LinearLayout.LayoutParams tl = Ui.lp(-2, -2);
        tl.leftMargin = Ui.px(16);
        h.addView(t, tl);
        h.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggleSade(); } });
        return h;
    }

    LinearLayout buildEta() {
        LinearLayout e = Ui.row(c);
        e.setPadding(Ui.px(20), 0, Ui.px(20), 0);
        TextView l = Ui.text(c, "Varış", 18, 0, false);
        l.setTag("dim");
        e.addView(l);
        etaT = Ui.text(c, "", 24, 0, true);
        LinearLayout.LayoutParams a = Ui.lp(-2, -2);
        a.leftMargin = a.rightMargin = Ui.px(14);
        e.addView(etaT, a);
        etaR = Ui.text(c, "", 18, 0, false);
        etaR.setTag("dim");
        e.addView(etaR);
        e.setVisibility(View.GONE);
        return e;
    }

    LinearLayout buildQuick() {
        LinearLayout q = Ui.row(c);
        View l = new View(c);
        q.addView(l, new LinearLayout.LayoutParams(0, 1, 1f));
        modeChip = chip("GECE", new Runnable() { public void run() {
            String m = P.s(c, P.MODE, "auto");
            P.put(c, P.MODE, "auto".equals(m) ? (pal.night ? "day" : "night") : "day".equals(m) ? "night" : "auto");
            setNight(DayNight.night(c)); refresh(); } });
        modeChip.setLetterSpacing(0.25f);
        q.addView(modeChip);
        View r = new View(c);
        q.addView(r, new LinearLayout.LayoutParams(0, 1, 1f));
        sadeChip = chip("Sade mod", new Runnable() { public void run() { toggleSade(); } });
        q.addView(sadeChip);
        q.addView(Ui.gap(c, 8));
        sunChip = chip("☀ 100%", new Runnable() { public void run() { int p = Bright.step(c); sunChip.setText("☀ " + p + "%"); } });
        q.addView(sunChip);
        return q;
    }

    TextView chip(String s, final Runnable r) {
        TextView t = Ui.text(c, s, 15, 0, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.px(16), 0, Ui.px(16), 0);
        t.setLayoutParams(Ui.lp(-2, -1));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        Ui.press(t);
        return t;
    }

    public void toggleSade() {
        sade = !sade;
        P.put(c, "sade", sade);
        refresh();
        if (onSade != null) onSade.run();
    }

    /** Set by the overlay so it can show or hide the dimming layer. */
    public Runnable onSade;

    TextView unit(String s) {
        TextView u = Ui.text(c, s, 14, 0, false);
        u.setTag("dim");
        u.setPadding(Ui.px(6), Ui.px(8), 0, 0);
        return u;
    }

    View sep() {
        View v = new View(c);
        v.setTag("sep");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.max(1, Ui.px(1)), Ui.px(34));
        p.leftMargin = Ui.px(24);
        p.rightMargin = Ui.px(24);
        v.setLayoutParams(p);
        return v;
    }

    LinearLayout buildMedia() {
        FrameLayout wrap = new FrameLayout(c);
        LinearLayout m = Ui.row(c);
        m.setPadding(Ui.px(18), 0, Ui.px(10), 0);
        src = Ui.text(c, "", 12, 0xFF06140B, true);
        src.setPadding(Ui.px(10), Ui.px(4), Ui.px(10), Ui.px(4));
        m.addView(src);
        m.addView(Ui.gap(c, 16));
        track = Ui.text(c, "", 19, 0, false);
        track.setEllipsize(android.text.TextUtils.TruncateAt.END);
        m.addView(track, new LinearLayout.LayoutParams(0, -2, 1f));
        time = Ui.text(c, "", 15, 0, false);
        time.setTag("dim");
        m.addView(time);
        m.addView(Ui.gap(c, 12));
        m.addView(ctl(R.drawable.ic_prev, new Runnable() { public void run() { Media.prev(); } }));
        pp = ctl(R.drawable.ic_play, new Runnable() { public void run() { Media.playPause(); } });
        m.addView(pp);
        m.addView(ctl(R.drawable.ic_next, new Runnable() { public void run() { Media.next(); } }));
        m.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Actions.panel(c, "music"); } });
        wrap.addView(m, new FrameLayout.LayoutParams(-1, -1));
        progressBg = new View(c);
        FrameLayout.LayoutParams pb = new FrameLayout.LayoutParams(-1, Ui.px(3), Gravity.BOTTOM);
        pb.leftMargin = Ui.px(18); pb.rightMargin = Ui.px(18); pb.bottomMargin = Ui.px(6);
        wrap.addView(progressBg, pb);
        progress = new View(c);
        FrameLayout.LayoutParams pf = new FrameLayout.LayoutParams(0, Ui.px(3), Gravity.BOTTOM);
        pf.leftMargin = Ui.px(18); pf.bottomMargin = Ui.px(6);
        wrap.addView(progress, pf);
        LinearLayout holder = Ui.col(c);
        holder.addView(wrap, Ui.lp(-1, -1));
        return holder;
    }

    ImageView ctl(int res, final Runnable r) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        int p = Ui.px(11);
        i.setPadding(p, p, p, p);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Ui.px(44), Ui.px(44));
        l.leftMargin = Ui.px(6);
        i.setLayoutParams(l);
        i.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        Ui.press(i);
        return i;
    }

    LinearLayout buildDock() {
        LinearLayout d = Ui.row(c);
        int[] icons = {R.drawable.ic_nav, R.drawable.ic_music, R.drawable.ic_phone, R.drawable.ic_car, R.drawable.ic_settings};
        String[] names = {"Harita", "Müzik", "Telefon", "Araç", "Ayarlar"};
        for (int i = 0; i < 5; i++) {
            final int k = i;
            LinearLayout b = Ui.col(c);
            b.setGravity(Gravity.CENTER);
            dockIcons[i] = Ui.icon(c, icons[i], 0, 26);
            dockLabels[i] = Ui.text(c, names[i], 14, 0, true);
            b.addView(dockIcons[i]);
            LinearLayout.LayoutParams tl = Ui.lp(-2, -2);
            tl.topMargin = Ui.px(5);
            b.addView(dockLabels[i], tl);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i > 0) lp.leftMargin = Ui.px(10);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(k); } });
            Ui.press(b);
            d.addView(b, lp);
        }
        return d;
    }

    void tap(int k) {
        switch (k) {
            case 0: active = 0; if (!Actions.openMap(c)) Actions.panel(c, "settings"); break;
            case 1: Actions.panel(c, "music"); break;
            case 2: Actions.phone(c); break;
            case 3: Actions.panel(c, "car"); break;
            case 4: Actions.panel(c, "settings"); break;
        }
    }

    // ---- painting ---------------------------------------------------------------------------

    public void setNight(boolean night) {
        if (pal.night == night) return;
        pal = Pal.of(night);
        paint();
    }

    void paint() {
        top.setBackground(Ui.round(pal.glass, 18, pal.glassLine));
        media.setBackground(Ui.round(pal.glass, 16, pal.glassLine));
        tint(top);
        tint(media);
        gear.setTextColor(pal.warn);
        progressBg.setBackground(Ui.round(pal.chip, 2, 0));
        for (int i = 0; i < 5; i++) {
            boolean on = i == active;
            int fill = on ? (pal.night ? 0xA6122A4E : 0xB3DCEBFF) : pal.glass;
            ((View) dockIcons[i].getParent()).setBackground(Ui.round(fill, 14, on ? 0xFF3D7FE0 : pal.glassLine));
            int col = on ? (pal.night ? 0xFFD9E8FF : 0xFF1F6FE0) : pal.text;
            dockIcons[i].setColorFilter(col);
            dockLabels[i].setTextColor(col);
        }
        pp.setBackground(Ui.round(0, 12, pal.text));
        pp.setColorFilter(pal.text);
        eta.setBackground(Ui.round(pal.glass, 14, pal.glassLine));
        tint(eta);
        for (TextView t : new TextView[]{modeChip, sadeChip, sunChip}) { t.setBackground(Ui.round(pal.glass, 18, pal.glassLine)); t.setTextColor(pal.text); }
        for (int i = 0; i < header.getChildCount(); i++) {
            View v = header.getChildAt(i);
            if (v instanceof TextView) ((TextView) v).setTextColor(pal.night ? 0xFFE6E9EE : 0xFF2B3038);
            else ((android.widget.ImageView) v).setColorFilter(pal.night ? null : new android.graphics.PorterDuffColorFilter(0xFF3A3F47, android.graphics.PorterDuff.Mode.SRC_ATOP));
        }
    }

    void tint(View v) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) tint(g.getChildAt(i));
            return;
        }
        Object tag = v.getTag();
        if (v == src || v == pp || "logo".equals(tag) || "hdr".equals(tag)) return;
        if ("sep".equals(tag)) v.setBackgroundColor(pal.text & 0x26FFFFFF);
        else if (v instanceof TextView) ((TextView) v).setTextColor("dim".equals(tag) ? pal.dim : pal.text);
        else if (v instanceof ImageView) ((ImageView) v).setColorFilter("icon".equals(tag) ? pal.dim : pal.text);
    }

    /** Fills in the numbers; cheap enough to call once a second. */
    public void refresh() {
        Date now = new Date();
        clock.setText(HM.format(now));
        date.setText(DAY.format(now));
        double v = Car.speed();
        speed.setText(v < 0 ? "--" : String.valueOf(Math.round(v)));
        gear.setText("");
        double r = Car.range(c);
        range.setText(r < 0 ? "--" : String.valueOf(Math.round(r)));
        range.setTextColor(r >= 0 && r < 60 ? 0xFFE53935 : pal.text);
        double l = Car.l100();
        cons.setText(l < 0 ? "" : String.format(Locale.getDefault(), "%.1f", l));
        consU.setVisibility(l < 0 ? View.GONE : View.VISIBLE);
        outdoor.setText(Double.isNaN(Car.outdoor) ? "--" : Math.round(Car.outdoor) + "°");
        coolant.setText(Double.isNaN(Car.coolant) ? "--" : Math.round(Car.coolant) + "°");
        String t = Media.title;
        if (t.length() == 0) {
            src.setVisibility(View.GONE);
            track.setText(Media.access(c) ? "Müzik çalmıyor" : "Müzik bilgisi için Ayarlar → Bildirim erişimi");
            track.setTextColor(pal.dim);
            time.setText("");
            progress.getLayoutParams().width = 0;
        } else {
            src.setVisibility(View.VISIBLE);
            src.setText(Media.source);
            src.setBackground(Ui.round(Media.color(Media.pkg), 20, 0));
            src.setTextColor(Media.color(Media.pkg) == 0xFF1DB954 ? 0xFF06140B : 0xFFFFFFFF);
            String a = Media.artist;
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(t);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, t.length(), 0);
            if (a.length() > 0) {
                int s0 = sb.length();
                sb.append("  ·  ").append(a);
                sb.setSpan(new android.text.style.ForegroundColorSpan(pal.dim), s0, sb.length(), 0);
            }
            track.setTextColor(pal.text);
            track.setText(sb);
            long p = Media.pos(), d = Media.duration;
            time.setText(d > 0 ? Media.mmss(p) + " / " + Media.mmss(d) : "");
            int w = progressBg.getWidth();
            progress.getLayoutParams().width = d > 0 && w > 0 ? (int) (w * Math.min(1.0, p / (double) d)) : 0;
            progress.setBackground(Ui.round(Media.color(Media.pkg), 2, 0));
        }
        progress.requestLayout();
        pp.setImageResource(Media.playing ? R.drawable.ic_pause : R.drawable.ic_play);
        // Sade: car info, arrival and the playing song stay lit; the rest sinks into low light
        float low = 0.28f;
        date.setVisibility(sade ? View.GONE : View.VISIBLE);
        header.setAlpha(sade ? low : 1f);
        dock.setAlpha(sade ? low : 1f);
        modeChip.setAlpha(sade ? low : 1f);
        media.setAlpha(sade && !Media.playing ? low : 1f);
        boolean nav = Nav.active();
        eta.setVisibility(sade && nav ? View.VISIBLE : View.GONE);
        if (nav) { etaT.setText(Nav.eta); etaR.setText(Nav.rest); }
        String m = P.s(c, P.MODE, "auto");
        modeChip.setText(pal.night ? "GECE" : "GÜNDÜZ");
        sadeChip.setText(sade ? "Tam mod" : "Sade mod");
        if (!"auto".equals(m)) modeChip.setText(modeChip.getText() + " ·");
    }
}
