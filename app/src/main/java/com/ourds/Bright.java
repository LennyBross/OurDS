package com.ourds;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

/** Screen brightness of the whole unit (so the map dims too); needs "modify system settings". */
public final class Bright {
    private Bright() {}

    public static boolean can(Context c) { return Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(c); }

    public static void ask(Context c) {
        try { c.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) { }
    }

    /** Percent 10..100. */
    public static int get(Context c) {
        try { return Math.round(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS) * 100f / 255f); } catch (Throwable t) { return 100; }
    }

    public static boolean set(Context c, int pct) {
        if (!can(c)) { ask(c); return false; }
        try {
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, Math.min(255, Math.round(pct * 255f / 100f))));
            return true;
        } catch (Throwable t) { Log.w("parlaklık " + t); return false; }
    }

    /** 100 → 70 → 45 → 25 → 100 */
    public static int step(Context c) {
        int now = get(c), next = now > 85 ? 70 : now > 57 ? 45 : now > 35 ? 25 : 100;
        set(c, next);
        return next;
    }
}
