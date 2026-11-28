package com.ourds;

import android.content.Context;

import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.Scanner;

/** Outdoor temperature from Open-Meteo (free, no key) at the car's position, every 20 minutes. */
public final class Weather {
    private Weather() {}
    static volatile long at;

    public static void tick(final Context c) {
        if (System.currentTimeMillis() - at < 20 * 60000L) return;
        at = System.currentTimeMillis();
        new Thread(new Runnable() { public void run() {
            try {
                double lat = P.d(c, P.LAT, 41.0), lon = P.d(c, P.LON, 29.0);
                URL u = new URL(String.format(Locale.ROOT, "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&current=temperature_2m", lat, lon));
                HttpURLConnection h = (HttpURLConnection) u.openConnection();
                h.setConnectTimeout(8000); h.setReadTimeout(8000);
                InputStream in = h.getInputStream();
                String s = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
                in.close();
                Car.outdoor = new JSONObject(s).getJSONObject("current").getDouble("temperature_2m");
                Car.fire();
            } catch (Throwable t) { at = System.currentTimeMillis() - 18 * 60000L; Log.w("hava " + t); }
        } }, "weather").start();
    }
}
