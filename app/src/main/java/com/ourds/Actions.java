package com.ourds;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

/** What the dock buttons open. */
public final class Actions {
    private Actions() {}

    public static final String MAPS = "com.google.android.apps.maps", WAZE = "com.waze";

    public static boolean installed(Context c, String pkg) {
        try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    public static String mapPkg(Context c) {
        String p = P.s(c, P.MAP_PKG, MAPS);
        if (installed(c, p)) return p;
        if (installed(c, MAPS)) return MAPS;
        if (installed(c, WAZE)) return WAZE;
        return null;
    }

    public static boolean openMap(Context c) {
        String p = mapPkg(c);
        if (p == null) return false;
        return launch(c, p);
    }

    public static boolean launch(Context c, String pkg) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try { c.startActivity(i); return true; } catch (Throwable t) { Log.w("launch " + pkg + " " + t); return false; }
    }

    public static void phone(Context c) {
        for (String p : new String[]{"com.tw.bt", "com.android.bluetooth.phone"}) if (installed(c, p) && launch(c, p)) return;
        try { c.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) { }
    }

    public static void panel(Context c, String which) {
        c.startActivity(new Intent(c, PanelActivity.class).putExtra("p", which)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
}
