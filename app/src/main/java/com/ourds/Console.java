package com.ourds;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.util.Collections;
import java.util.Locale;
import java.util.Random;

/**
 * Remote support on the local network (off by default): http://<ip>:8088/k?pin=PIN&c=durum
 * Commands: durum, log, crash, guncelle, sh <command>.
 */
public final class Console {
    private Console() {}
    static ServerSocket ss;
    static Context app;

    public static String pin(Context c) {
        String p = P.s(c, P.CONSOLE_PIN, "");
        if (p.length() == 0) { p = String.format(Locale.ROOT, "%04d", new Random().nextInt(10000)); P.put(c, P.CONSOLE_PIN, p); }
        return p;
    }

    public static String address(Context c) { return ip() + ":8088 · PIN " + pin(c); }

    static String ip() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (InetAddress a : Collections.list(n.getInetAddresses()))
                    if (!a.isLoopbackAddress() && a instanceof Inet4Address) return a.getHostAddress();
        } catch (Throwable ignored) { }
        return "?";
    }

    public static synchronized void start(Context c) {
        if (ss != null) return;
        app = c.getApplicationContext();
        pin(app);
        new Thread(new Runnable() { public void run() {
            try {
                ss = new ServerSocket(8088);
                while (ss != null) {
                    final Socket s = ss.accept();
                    new Thread(new Runnable() { public void run() { serve(s); } }).start();
                }
            } catch (Throwable t) { Log.w("konsol " + t); ss = null; }
        } }, "console").start();
    }

    public static synchronized void stop() { try { if (ss != null) ss.close(); } catch (Throwable ignored) { } ss = null; }

    static void serve(Socket s) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            String line = r.readLine();
            String body = "?";
            if (line != null && line.startsWith("GET ")) {
                String path = line.split(" ")[1];
                String q = path.contains("?") ? path.substring(path.indexOf('?') + 1) : "";
                String pin = "", cmd = "durum";
                for (String kv : q.split("&")) {
                    int i = kv.indexOf('=');
                    if (i < 0) continue;
                    String k = kv.substring(0, i), v = URLDecoder.decode(kv.substring(i + 1), "UTF-8");
                    if (k.equals("pin")) pin = v; else if (k.equals("c")) cmd = v;
                }
                body = pin.equals(pin(app)) ? run(cmd) : "PIN yanlış";
            }
            byte[] b = body.getBytes("UTF-8");
            OutputStream o = s.getOutputStream();
            o.write(("HTTP/1.0 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: " + b.length + "\r\n\r\n").getBytes("UTF-8"));
            o.write(b);
            o.flush();
        } catch (Throwable ignored) { }
        try { s.close(); } catch (Throwable ignored) { }
    }

    static String run(String cmd) {
        String c = cmd.trim(), a = "";
        int sp = c.indexOf(' ');
        if (sp > 0) { a = c.substring(sp + 1); c = c.substring(0, sp); }
        switch (c) {
            case "durum": return state();
            case "log": return Log.dump();
            case "crash": { File f = new File(app.getFilesDir(), "crash.txt"); try { return f.exists() ? new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8") : "(yok)"; } catch (Throwable t) { return t.toString(); } }
            case "guncelle": Updater.checkNow(app, true); return "Güncelleme başlatıldı";
            case "sh": return sh(a);
            default: return "komutlar: durum, log, crash, guncelle, sh <komut>";
        }
    }

    static String state() {
        String ver = "";
        try { ver = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName; } catch (Exception ignored) { }
        return "OurDS " + ver + " · Android SDK " + android.os.Build.VERSION.SDK_INT + " · " + android.os.Build.MODEL
                + "\nOBD: " + Car.obdState + " · hız " + Math.round(Car.speed()) + " · devir " + Math.round(Car.rpm) + " · su " + Car.coolant + " · akü " + Car.volt
                + "\nKm: " + Math.round(Car.odo(app)) + " · menzil " + Math.round(Car.range(app)) + " · bakıma " + Math.round(Car.serviceLeft(app))
                + "\nMüzik: " + Media.source + " · " + Media.title + " · " + Media.artist + " · erişim " + Media.access(app)
                + "\nÜstte gösterme: " + OverlayService.can(app) + " · kullanım erişimi " + OverlayService.usageAccess(app) + " · önde: " + OverlayService.fg
                + "\nHarita: " + Actions.mapPkg(app) + " · gece " + DayNight.night(app) + " · dış " + Car.outdoor
                + "\nGüncelleme: " + Updater.status;
    }

    static String sh(String c) {
        try {
            Process p = new ProcessBuilder("sh", "-c", c).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            StringBuilder b = new StringBuilder();
            String l;
            long end = System.currentTimeMillis() + 20000;
            while ((l = r.readLine()) != null && b.length() < 60000 && System.currentTimeMillis() < end) b.append(l).append('\n');
            p.destroy();
            return b.length() == 0 ? "(çıktı yok)" : b.toString();
        } catch (Throwable t) { return "hata " + t; }
    }
}
