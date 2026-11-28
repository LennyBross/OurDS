package com.ourds;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Updates from the OurDS GitHub releases: resumable download, then Android's installer. */
public final class Updater {
    private Updater() {}
    static final String REPO = "LennyBross/OurDS";
    public static volatile String status = "Kontrol et";
    static volatile boolean busy;
    static volatile long lastCheck;

    public static void checkLater(final Context c) {
        if (System.currentTimeMillis() - lastCheck < 6 * 3600000L) return;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { checkNow(c, false); } }, 60000);
    }

    /** install=true downloads and installs a newer build; false only reports. */
    public static void checkNow(final Context c, final boolean install) {
        if (busy) return;
        busy = true;
        lastCheck = System.currentTimeMillis();
        status = "Kontrol ediliyor…";
        new Thread(new Runnable() { public void run() {
            try {
                JSONObject r = new JSONObject(get("https://api.github.com/repos/" + REPO + "/releases/latest"));
                Matcher m = Pattern.compile("versionCode=(\\d+)").matcher(r.optString("body"));
                int code = m.find() ? Integer.parseInt(m.group(1)) : 0;
                int mine = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
                String url = null;
                JSONArray as = r.optJSONArray("assets");
                for (int i = 0; as != null && i < as.length(); i++) if ("OurDS.apk".equals(as.getJSONObject(i).optString("name"))) url = as.getJSONObject(i).optString("browser_download_url");
                if (code <= mine || url == null) { status = "Güncel (" + r.optString("tag_name") + ")"; return; }
                if (!install) { status = "Yeni sürüm: " + r.optString("tag_name") + " · dokun"; return; }
                File f = new File(c.getExternalCacheDir() != null ? c.getExternalCacheDir() : c.getCacheDir(), "OurDS-" + code + ".apk");
                download(url, f);
                status = "Yükleniyor…";
                installApk(c, f);
            } catch (Throwable t) {
                status = "Hata: " + t.getClass().getSimpleName();
                Log.w("güncelleme " + t);
            } finally { busy = false; }
        } }, "update").start();
    }

    static String get(String u) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
        h.setConnectTimeout(10000); h.setReadTimeout(15000);
        h.setRequestProperty("Accept", "application/vnd.github+json");
        InputStream in = h.getInputStream();
        try { return new Scanner(in, "UTF-8").useDelimiter("\\A").next(); } finally { in.close(); }
    }

    /** Up to 8 tries, each resuming where the last stopped (weak hotspot connections). */
    static void download(String url, File f) throws Exception {
        long total = -1;
        for (int attempt = 0; attempt < 8; attempt++) {
            long got = f.exists() ? f.length() : 0;
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
                h.setInstanceFollowRedirects(true);
                h.setConnectTimeout(15000); h.setReadTimeout(30000);
                if (got > 0) h.setRequestProperty("Range", "bytes=" + got + "-");
                int rc = h.getResponseCode();
                if (rc == 416) return;
                boolean partial = rc == 206;
                if (!partial) got = 0;
                long len = h.getContentLength();
                if (len > 0) total = got + len;
                InputStream in = h.getInputStream();
                OutputStream out = new FileOutputStream(f, partial);
                byte[] buf = new byte[32768];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    got += n;
                    if (total > 0) status = "İniyor %" + (got * 100 / total);
                }
                out.close(); in.close();
                if (total <= 0 || got >= total) return;
            } catch (Exception e) {
                Log.w("indirme " + attempt + " " + e);
                Thread.sleep(2000L * (attempt + 1));
            }
        }
        throw new Exception("indirilemedi");
    }

    static void installApk(Context c, File f) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(p);
        PackageInstaller.Session s = pi.openSession(id);
        try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("ourds", 0, f.length())) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            s.fsync(out);
        }
        Intent i = new Intent(c, Done.class);
        PendingIntent pi2 = PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? 0x02000000 : 0));
        s.commit(pi2.getIntentSender());
        s.close();
    }

    /** The installer's answer: show Android's confirm screen when it asks for one. */
    public static class Done extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                status = "Onay bekleniyor: Yükle'ye bas";
            } else if (st == PackageInstaller.STATUS_SUCCESS) status = "Yüklendi";
            else status = "Yüklenemedi: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Log.w("kurulum " + status);
        }
    }
}
