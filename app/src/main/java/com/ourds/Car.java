package com.ourds;

import android.content.Context;

import java.util.concurrent.CopyOnWriteArrayList;

/** Live car state (from OBD, GPS and the stored figures) that every screen reads. */
public final class Car {
    private Car() {}

    public static volatile double obdSpeed = -1, gpsSpeed = -1, rpm = -1, coolant = Double.NaN, volt = Double.NaN;
    public static volatile double fuelRate = -1;   // L/h from PID 015E when the car reports it
    public static volatile double outdoor = Double.NaN;
    public static volatile long obdAt, gpsAt;
    public static volatile String obdState = "kapalı";

    public interface L { void changed(); }
    static final CopyOnWriteArrayList<L> ls = new CopyOnWriteArrayList<>();
    public static void listen(L l) { ls.addIfAbsent(l); }
    public static void unlisten(L l) { ls.remove(l); }
    public static void fire() { for (L l : ls) try { l.changed(); } catch (Throwable ignored) { } }

    /** km/h: the car's own speed when OBD is fresh, otherwise GPS. */
    public static double speed() {
        long now = System.currentTimeMillis();
        if (obdSpeed >= 0 && now - obdAt < 4000) return obdSpeed;
        if (gpsSpeed >= 0 && now - gpsAt < 5000) return gpsSpeed;
        return -1;
    }

    /** Odometer: the reading typed in plus the GPS distance driven since. */
    public static double odo(Context c) {
        return P.d(c, P.ODO_BASE, 0) + Math.max(0, P.d(c, P.GPS_KM, 0) - P.d(c, P.ODO_GPS0, 0));
    }

    public static void setOdo(Context c, double km) {
        P.putD(c, P.ODO_BASE, km);
        P.putD(c, P.ODO_GPS0, P.d(c, P.GPS_KM, 0));
    }

    /** Range: what the cluster showed when it was typed in, minus the distance driven since. */
    public static double range(Context c) {
        double r = P.d(c, P.RANGE, -1);
        if (r < 0) return -1;
        return Math.max(0, r - Math.max(0, odo(c) - P.d(c, P.RANGE_ODO, odo(c))));
    }

    public static void setRange(Context c, double km) {
        P.putD(c, P.RANGE, km);
        P.putD(c, P.RANGE_ODO, odo(c));
        P.put(c, P.RANGE_AT, System.currentTimeMillis());
    }

    public static double serviceLeft(Context c) {
        double n = P.d(c, P.SVC_NEXT, -1);
        return n < 0 ? Double.NaN : n - odo(c);
    }

    /** L/100 km from the fuel rate and speed, only when the car reports a fuel rate. */
    public static double l100() {
        double v = speed();
        if (fuelRate < 0 || System.currentTimeMillis() - obdAt > 5000 || v < 5) return -1;
        return fuelRate / v * 100.0;
    }
}
