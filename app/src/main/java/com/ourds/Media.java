package com.ourds;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** What is playing, from whichever app plays it (Spotify, YT Music, the phone over Bluetooth…). */
public final class Media {
    private Media() {}

    public static volatile String title = "", artist = "", source = "", pkg = "";
    public static volatile long duration, position, posAt;
    public static volatile boolean playing;

    static MediaController ctl;
    static MediaSessionManager msm;
    static final Handler H = new Handler(Looper.getMainLooper());
    static final CopyOnWriteArrayList<Runnable> ls = new CopyOnWriteArrayList<>();
    static Context app;

    public static void listen(Runnable r) { ls.addIfAbsent(r); }
    public static void unlisten(Runnable r) { ls.remove(r); }
    static void fire() { for (Runnable r : ls) try { r.run(); } catch (Throwable ignored) { } }

    public static boolean access(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    static final MediaController.Callback CB = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(PlaybackState s) { read(); }
        @Override public void onMetadataChanged(MediaMetadata m) { read(); }
        @Override public void onSessionDestroyed() { pick(); }
    };

    static final MediaSessionManager.OnActiveSessionsChangedListener SL = new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override public void onActiveSessionsChanged(List<MediaController> l) { pick(); }
    };

    public static synchronized void start(Context c) {
        app = c.getApplicationContext();
        if (!access(app)) return;
        try {
            if (msm == null) {
                msm = (MediaSessionManager) app.getSystemService(Context.MEDIA_SESSION_SERVICE);
                msm.addOnActiveSessionsChangedListener(SL, new ComponentName(app, MediaListener.class), H);
            }
            pick();
        } catch (Throwable t) { Log.w("media start " + t); }
    }

    /** The session that plays now, else the most recent one. */
    static synchronized void pick() {
        try {
            List<MediaController> l = msm.getActiveSessions(new ComponentName(app, MediaListener.class));
            MediaController best = null;
            for (MediaController m : l) {
                PlaybackState s = m.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) { best = m; break; }
            }
            if (best == null && !l.isEmpty()) best = l.get(0);
            if (ctl != null && (best == null || !ctl.getSessionToken().equals(best.getSessionToken()))) ctl.unregisterCallback(CB);
            if (best != null && (ctl == null || !ctl.getSessionToken().equals(best.getSessionToken()))) best.registerCallback(CB, H);
            ctl = best;
        } catch (Throwable t) { Log.w("media pick " + t); }
        read();
    }

    static void read() {
        MediaController m = ctl;
        if (m == null) { title = ""; artist = ""; source = ""; pkg = ""; playing = false; fire(); return; }
        MediaMetadata md = m.getMetadata();
        PlaybackState s = m.getPlaybackState();
        pkg = m.getPackageName();
        source = label(pkg);
        title = md == null ? "" : nz(md.getString(MediaMetadata.METADATA_KEY_TITLE));
        artist = md == null ? "" : nz(md.getString(MediaMetadata.METADATA_KEY_ARTIST));
        if (artist.length() == 0 && md != null) artist = nz(md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
        duration = md == null ? 0 : md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
        position = s == null ? 0 : s.getPosition();
        posAt = s == null ? 0 : s.getLastPositionUpdateTime();
        String key = title + "|" + artist;
        if (!key.equals(lastKey) && app != null) { lastKey = key; try { Eq.apply(app); } catch (Throwable ignored) { } }
        fire();
    }
    static String lastKey = "";

    /** Position now, counting the time since the app last reported it. */
    public static long pos() {
        if (!playing || posAt == 0) return position;
        long p = position + (android.os.SystemClock.elapsedRealtime() - posAt);
        return duration > 0 ? Math.min(p, duration) : p;
    }

    static String nz(String s) { return s == null ? "" : s; }

    public static String label(String p) {
        if (p == null) return "";
        switch (p) {
            case "com.spotify.music": return "Spotify";
            case "com.google.android.apps.youtube.music": return "YT Music";
            case "com.google.android.youtube": return "YouTube";
            case "com.tw.bt": case "com.android.bluetooth": return "Telefon";
            case "com.tw.music": return "USB";
            case "com.tw.radio": return "Radyo";
        }
        if (p.contains("bt") || p.contains("bluetooth")) return "Telefon";
        try {
            PackageManager pm = app.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString();
        } catch (Throwable t) { return p; }
    }

    public static int color(String p) {
        if ("com.spotify.music".equals(p)) return 0xFF1DB954;
        if (p != null && p.contains("youtube")) return 0xFFFF3B30;
        return 0xFF2D8CFF;
    }

    public static void playPause() { if (ctl != null) { if (playing) ctl.getTransportControls().pause(); else ctl.getTransportControls().play(); } }
    public static void next() { if (ctl != null) ctl.getTransportControls().skipToNext(); }
    public static void prev() { if (ctl != null) ctl.getTransportControls().skipToPrevious(); }

    public static String mmss(long ms) {
        if (ms <= 0) return "0:00";
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}
