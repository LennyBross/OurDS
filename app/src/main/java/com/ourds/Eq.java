package com.ourds;

import android.content.Context;
import android.media.audiofx.Equalizer;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;
import java.util.Scanner;

/**
 * EQ: ten-band presets mapped onto whatever bands the unit's global equalizer offers.
 * "Akıllı" picks the preset from the playing artist's genre (MusicBrainz tags, cached per artist).
 * The Denon amplifier already adapts EQ to speed, so nothing here follows speed.
 */
public final class Eq {
    private Eq() {}
    public static final String KEY = "eq";
    public static final String[] NAMES = {"Akıllı", "Düz", "DS Hi-Fi", "Bas+", "Vokal", "Pop", "Rock", "Klasik", "Caz", "Gece", "Konuşma"};
    static final int[] F = {32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};
    static final int[][] PRE = {
            {0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {3, 2, 1, 0, -1, 0, 1, 2, 3, 2}, {6, 5, 4, 2, 0, 0, 0, 0, 0, 0}, {-2, -1, 0, 1, 3, 4, 3, 1, 0, -1},
            {1, 2, 3, 1, 0, -1, 0, 1, 2, 2}, {4, 3, 1, -1, -2, 0, 2, 3, 4, 4}, {3, 2, 1, 0, 0, 0, -1, 1, 2, 3}, {2, 1, 0, 1, -1, -1, 0, 1, 2, 2},
            {4, 3, 1, 0, 0, 0, 0, 1, 2, 1}, {-4, -3, -1, 1, 3, 4, 3, 1, -1, -3}};
    public static volatile String status = "denenmedi", smartWhy = "";
    static Equalizer eq;
    static volatile String lastArtist = "";

    public static String label(Context c) {
        String n = P.s(c, KEY, "Akıllı");
        return "Akıllı".equals(n) && smartWhy.length() > 0 ? "Akıllı · " + smartWhy : n;
    }

    static int[] preset(String name) {
        for (int i = 1; i < NAMES.length; i++) if (NAMES[i].equals(name)) return PRE[i - 1];
        return PRE[1];
    }

    /** Applies the chosen (or, for Akıllı, the guessed) curve to the unit's global equalizer. */
    public static void apply(Context c) {
        String name = P.s(c, KEY, "Akıllı");
        int[] curve = preset("Akıllı".equals(name) ? smartPreset(c) : name);
        try {
            if (eq == null) { eq = new Equalizer(1000, 0); }
            eq.setEnabled(true);
            short n = eq.getNumberOfBands();
            short[] r = eq.getBandLevelRange();
            for (short b = 0; b < n; b++) {
                int fc = eq.getCenterFreq(b) / 1000;
                double db = interp(curve, fc);
                int mb = (int) Math.round(db * 100);
                eq.setBandLevel(b, (short) Math.max(r[0], Math.min(r[1], mb)));
            }
            status = "uygulandı · " + n + " bant";
        } catch (Throwable t) {
            status = "cihaz izin vermiyor (" + t.getClass().getSimpleName() + ")";
            eq = null;
        }
    }

    public static String bandsText() {
        try { Equalizer e = eq != null ? eq : new Equalizer(0, 0); StringBuilder b = new StringBuilder();
            for (short i = 0; i < e.getNumberOfBands(); i++) b.append(i == 0 ? "" : " · ").append(e.getCenterFreq(i) / 1000).append(" Hz");
            if (e != eq) e.release(); return b.toString();
        } catch (Throwable t) { return "okunamadı"; }
    }

    /** dB of the ten-band curve at frequency f (log interpolation). */
    static double interp(int[] curve, int f) {
        if (f <= F[0]) return curve[0];
        for (int i = 1; i < F.length; i++) if (f <= F[i]) {
            double t = (Math.log(f) - Math.log(F[i - 1])) / (Math.log(F[i]) - Math.log(F[i - 1]));
            return curve[i - 1] + (curve[i] - curve[i - 1]) * t;
        }
        return curve[F.length - 1];
    }

    /** Preset for the playing artist: cached genre → preset; unknown artists are looked up once. */
    static String smartPreset(final Context c) {
        final String a = Media.artist.trim();
        if (a.length() == 0) { smartWhy = "DS Hi-Fi"; return "DS Hi-Fi"; }
        String g = P.s(c, "genre:" + a.toLowerCase(Locale.ROOT), "");
        if (g.length() == 0 && !a.equals(lastArtist)) {
            lastArtist = a;
            new Thread(new Runnable() { public void run() {
                try {
                    URL u = new URL("https://musicbrainz.org/ws/2/artist/?fmt=json&limit=1&query=" + URLEncoder.encode("artist:\"" + a + "\"", "UTF-8"));
                    HttpURLConnection h = (HttpURLConnection) u.openConnection();
                    h.setRequestProperty("User-Agent", "OurDS/0.2 (car launcher)");
                    h.setConnectTimeout(8000); h.setReadTimeout(8000);
                    String s = new Scanner(h.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                    JSONArray arts = new JSONObject(s).optJSONArray("artists");
                    StringBuilder tags = new StringBuilder();
                    JSONArray tg = arts != null && arts.length() > 0 ? arts.getJSONObject(0).optJSONArray("tags") : null;
                    for (int i = 0; tg != null && i < tg.length(); i++) tags.append(tg.getJSONObject(i).optString("name")).append(',');
                    P.put(c, "genre:" + a.toLowerCase(Locale.ROOT), tags.length() == 0 ? "?" : tags.toString());
                    apply(c);
                } catch (Throwable t) { Log.w("tür " + t); }
            } }, "genre").start();
        }
        String p = fromTags(g);
        smartWhy = p;
        return p;
    }

    static String fromTags(String t) {
        t = t.toLowerCase(Locale.ROOT);
        if (t.contains("classical") || t.contains("orchestra")) return "Klasik";
        if (t.contains("jazz") || t.contains("blues")) return "Caz";
        if (t.contains("metal") || t.contains("rock")) return "Rock";
        if (t.contains("hip hop") || t.contains("rap") || t.contains("electronic") || t.contains("house") || t.contains("techno")) return "Bas+";
        if (t.contains("pop")) return "Pop";
        if (t.contains("folk") || t.contains("singer-songwriter") || t.contains("ballad") || t.contains("arabesk")) return "Vokal";
        if (t.contains("podcast") || t.contains("spoken")) return "Konuşma";
        return "DS Hi-Fi";
    }
}
