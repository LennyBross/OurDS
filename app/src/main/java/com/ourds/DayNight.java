package com.ourds;

import android.content.Context;

import java.util.Calendar;
import java.util.TimeZone;

/** Night between sunset and sunrise at the car's position (or the user's fixed choice). */
public final class DayNight {
    private DayNight() {}

    public static boolean night(Context c) {
        String m = P.s(c, P.MODE, "auto");
        if ("day".equals(m)) return false;
        if ("night".equals(m)) return true;
        double lat = P.d(c, P.LAT, 41.0), lon = P.d(c, P.LON, 29.0);
        Calendar now = Calendar.getInstance();
        double[] rs = sun(now, lat, lon);
        double h = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0;
        return h < rs[0] || h > rs[1];
    }

    /** Sunrise and sunset in local hours (NOAA approximation, good to a few minutes). */
    static double[] sun(Calendar cal, double lat, double lon) {
        int doy = cal.get(Calendar.DAY_OF_YEAR);
        double g = 2 * Math.PI / 365 * (doy - 1);
        double eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
        double decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g)
                + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
        double r = Math.toRadians(lat);
        double cosH = (Math.cos(Math.toRadians(90.833)) - Math.sin(r) * Math.sin(decl)) / (Math.cos(r) * Math.cos(decl));
        cosH = Math.max(-1, Math.min(1, cosH));
        double ha = Math.toDegrees(Math.acos(cosH));
        double tz = TimeZone.getDefault().getOffset(cal.getTimeInMillis()) / 3600000.0;
        double noon = 720 - 4 * lon - eq + tz * 60;
        return new double[]{(noon - 4 * ha) / 60.0, (noon + 4 * ha) / 60.0};
    }
}
