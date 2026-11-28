package com.ourds;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Arrival time and distance read from the map app's navigation notification (Google Maps / Waze). */
public final class Nav {
    private Nav() {}
    public static volatile String eta = "", rest = "";
    public static volatile long at;
    static final Pattern HM = Pattern.compile("\\b([01]?\\d|2[0-3])[:.]([0-5]\\d)\\b");
    static final Pattern MIN = Pattern.compile("(\\d+\\s*(sa|saat|h)\\s*)?\\d+\\s*(dk|dakika|min)", Pattern.CASE_INSENSITIVE);
    static final Pattern KM = Pattern.compile("\\d+([.,]\\d+)?\\s*(km|m)\\b");

    public static boolean active() { return eta.length() > 0 && System.currentTimeMillis() - at < 90000; }

    static void posted(StatusBarNotification sbn) {
        String p = sbn.getPackageName();
        if (!Actions.MAPS.equals(p) && !Actions.WAZE.equals(p)) return;
        Notification n = sbn.getNotification();
        if (n == null || (n.flags & Notification.FLAG_ONGOING_EVENT) == 0) return;
        Bundle e = n.extras;
        StringBuilder all = new StringBuilder();
        for (String k : new String[]{Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_SUB_TEXT, Notification.EXTRA_BIG_TEXT, Notification.EXTRA_INFO_TEXT}) {
            CharSequence v = e.getCharSequence(k);
            if (v != null) all.append(v).append(" · ");
        }
        String s = all.toString();
        Matcher t = HM.matcher(s), m = MIN.matcher(s);
        String time = null;
        while (t.find()) time = t.group(1) + ":" + t.group(2);   // the last clock time is the arrival
        if (time == null) return;
        String dur = m.find() ? m.group().trim() : "";
        String dist = "";
        Matcher k = KM.matcher(s);
        while (k.find()) dist = k.group();
        eta = time;
        rest = (dur + (dur.length() > 0 && dist.length() > 0 ? " · " : "") + dist).trim();
        at = System.currentTimeMillis();
    }

    static void removed(StatusBarNotification sbn) {
        String p = sbn.getPackageName();
        if (Actions.MAPS.equals(p) || Actions.WAZE.equals(p)) { if ((sbn.getNotification().flags & Notification.FLAG_ONGOING_EVENT) != 0) eta = ""; }
    }
}
