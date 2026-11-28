package com.ourds;

import android.content.Context;
import android.content.SharedPreferences;

/** All settings and stored car figures, in one place. */
public final class P {
    private P() {}

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("ourds", Context.MODE_PRIVATE); }

    public static String s(Context c, String k, String d) { return sp(c).getString(k, d); }
    public static boolean b(Context c, String k, boolean d) { return sp(c).getBoolean(k, d); }
    public static long l(Context c, String k, long d) { return sp(c).getLong(k, d); }
    public static double d(Context c, String k, double def) {
        try { return Double.parseDouble(sp(c).getString(k, String.valueOf(def))); } catch (Exception e) { return def; }
    }

    public static void put(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }
    public static void put(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }
    public static void put(Context c, String k, long v) { sp(c).edit().putLong(k, v).apply(); }
    public static void putD(Context c, String k, double v) { sp(c).edit().putString(k, String.valueOf(v)).apply(); }

    // keys
    public static final String MAP_PKG = "map_pkg";          // com.google.android.apps.maps | com.waze
    public static final String AUTO_MAP = "auto_map";        // open the map when Home is pressed
    public static final String MODE = "mode";                // auto | day | night
    public static final String OBD_ADDR = "obd_addr";
    public static final String ODO_BASE = "odo_base", ODO_GPS0 = "odo_gps0", GPS_KM = "gps_km";
    public static final String RANGE = "range", RANGE_ODO = "range_odo", RANGE_AT = "range_at";
    public static final String SVC_NEXT = "svc_next", SVC_LAST = "svc_last", SVC_DATE = "svc_date", SVC_ITEMS = "svc_items";
    public static final String LAT = "lat", LON = "lon";
    public static final String CONSOLE = "console", CONSOLE_PIN = "console_pin";

    /** The owner's figures (DS4, 28.11.2026), written once; edits on the car page win afterwards. */
    public static void seed(Context c) {
        if (b(c, "seeded", false)) return;
        putD(c, ODO_BASE, 166789);
        putD(c, ODO_GPS0, d(c, GPS_KM, 0));
        putD(c, SVC_NEXT, 173737);
        putD(c, SVC_LAST, 153737);
        put(c, SVC_DATE, "22.10.2026");
        put(c, SVC_ITEMS, "Motor yağı, yağ filtresi, polen filtresi");
        putD(c, RANGE, 290);
        putD(c, RANGE_ODO, 166789);
        put(c, RANGE_AT, System.currentTimeMillis());
        put(c, MAP_PKG, "com.google.android.apps.maps");
        put(c, AUTO_MAP, true);
        put(c, "seeded", true);
    }
}
