package com.ourds;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

/** GPS speed, distance driven (for the odometer and range) and the position for day/night and weather. */
public final class Gps implements LocationListener {
    private static Gps inst;
    private final Context c;
    private Location last;

    private Gps(Context c) { this.c = c.getApplicationContext(); }

    @SuppressLint("MissingPermission")
    public static synchronized void start(Context c) {
        if (inst != null) return;
        if (c.checkCallingOrSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        inst = new Gps(c);
        try {
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, inst, Looper.getMainLooper());
        } catch (Throwable t) { Log.w("gps " + t); inst = null; }
    }

    @Override public void onLocationChanged(Location l) {
        Car.gpsSpeed = l.hasSpeed() ? l.getSpeed() * 3.6 : -1;
        Car.gpsAt = System.currentTimeMillis();
        if (last != null && l.getAccuracy() < 30 && l.hasSpeed() && l.getSpeed() > 1.0) {
            double km = last.distanceTo(l) / 1000.0;
            if (km < 0.5) P.putD(c, P.GPS_KM, P.d(c, P.GPS_KM, 0) + km);
        }
        if (l.getAccuracy() < 50) {
            if (last == null || last.distanceTo(l) > 1000 || P.d(c, P.LAT, 999) == 999) { P.putD(c, P.LAT, l.getLatitude()); P.putD(c, P.LON, l.getLongitude()); }
            last = l;
        }
        Car.fire();
    }

    @Override public void onStatusChanged(String p, int s, Bundle b) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }
}
