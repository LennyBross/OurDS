package com.ourds;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.UUID;

/**
 * ELM327 over classic Bluetooth, read-only: standard OBD PIDs only (speed, rpm, coolant, fuel rate,
 * battery). Nothing is ever written to the car's modules.
 */
public final class Obd implements Runnable {
    static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static Obd inst;
    private final Context c;
    private volatile boolean stop;
    private BluetoothSocket sock;
    private boolean fuelRateOk = true;

    private Obd(Context c) { this.c = c.getApplicationContext(); }

    public static synchronized void start(Context c) {
        if (inst != null) return;
        inst = new Obd(c);
        new Thread(inst, "obd").start();
    }

    public static synchronized void restart(Context c) {
        if (inst != null) { inst.stop = true; try { if (inst.sock != null) inst.sock.close(); } catch (Throwable ignored) { } inst = null; }
        start(c);
    }

    /** The saved adapter, else the first paired device whose name looks like an OBD dongle. */
    static BluetoothDevice device(Context c) {
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null) return null;
        String addr = P.s(c, P.OBD_ADDR, "");
        try {
            for (BluetoothDevice d : a.getBondedDevices()) {
                if (addr.length() > 0) { if (d.getAddress().equalsIgnoreCase(addr)) return d; continue; }
                String n = d.getName() == null ? "" : d.getName().toUpperCase(Locale.ROOT);
                if (n.contains("OBD") || n.contains("ELM") || n.contains("V-LINK") || n.contains("VLINK") || n.contains("KONNWEI")) return d;
            }
        } catch (SecurityException ignored) { }
        return null;
    }

    @Override public void run() {
        int wait = 3000;
        while (!stop) {
            try {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a == null) { state("Bluetooth yok"); return; }
                if (!a.isEnabled()) { state("Bluetooth kapalı"); try { a.enable(); } catch (Throwable ignored) { } sleep(5000); continue; }
                BluetoothDevice d = device(c);
                if (d == null) { state("OBD eşleşmemiş"); sleep(15000); continue; }
                state("bağlanıyor · " + d.getName());
                a.cancelDiscovery();
                sock = connect(d);
                InputStream in = sock.getInputStream();
                OutputStream out = sock.getOutputStream();
                for (String s : new String[]{"ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0"}) cmd(in, out, s, s.equals("ATZ") ? 2500 : 1500);
                cmd(in, out, "0100", 6000);
                state("bağlı · " + d.getName());
                wait = 3000;
                int n = 0;
                while (!stop) {
                    double v = num(cmd(in, out, "010D", 1500), "410D", 1);
                    if (v >= 0) { Car.obdSpeed = v; Car.obdAt = System.currentTimeMillis(); }
                    double r = num(cmd(in, out, "010C", 1500), "410C", 2);
                    if (r >= 0) Car.rpm = r / 4.0;
                    if (n % 5 == 0) {
                        double t = num(cmd(in, out, "0105", 1500), "4105", 1);
                        if (t >= 0) Car.coolant = t - 40;
                        String rv = cmd(in, out, "ATRV", 1500).replace("V", "").trim();
                        try { Car.volt = Double.parseDouble(rv); } catch (Exception ignored) { }
                        if (fuelRateOk) {
                            double f = num(cmd(in, out, "015E", 1500), "415E", 2);
                            if (f >= 0) Car.fuelRate = f / 20.0; else if (n > 20) fuelRateOk = false;
                        }
                    }
                    n++;
                    Car.fire();
                    sleep(250);
                }
            } catch (Throwable t) {
                state("koptu · " + t.getClass().getSimpleName());
                Log.w("obd " + t);
            }
            try { if (sock != null) sock.close(); } catch (Throwable ignored) { }
            sleep(wait);
            wait = Math.min(wait * 2, 30000);
        }
    }

    static BluetoothSocket connect(BluetoothDevice d) throws Exception {
        try { BluetoothSocket s = d.createRfcommSocketToServiceRecord(SPP); s.connect(); return s; }
        catch (Exception e1) {
            try { BluetoothSocket s = d.createInsecureRfcommSocketToServiceRecord(SPP); s.connect(); return s; }
            catch (Exception e2) {
                BluetoothSocket s = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                s.connect();
                return s;
            }
        }
    }

    /** Sends one command and reads up to the '>' prompt. */
    static String cmd(InputStream in, OutputStream out, String c, int timeout) throws Exception {
        while (in.available() > 0) in.read();
        out.write((c + "\r").getBytes("US-ASCII"));
        out.flush();
        StringBuilder b = new StringBuilder();
        long end = System.currentTimeMillis() + timeout;
        while (System.currentTimeMillis() < end) {
            if (in.available() > 0) {
                int ch = in.read();
                if (ch == '>') break;
                b.append((char) ch);
            } else Thread.sleep(10);
        }
        return b.toString().replace("\r", " ").replace("\n", " ").trim();
    }

    /** Value of a reply like "410D3C" (bytes after the header), or -1. */
    static double num(String r, String head, int bytes) {
        String s = r.replace(" ", "").toUpperCase(Locale.ROOT);
        int i = s.indexOf(head);
        if (i < 0 || s.length() < i + head.length() + bytes * 2) return -1;
        try { return Long.parseLong(s.substring(i + head.length(), i + head.length() + bytes * 2), 16); } catch (Exception e) { return -1; }
    }

    void state(String s) { Car.obdState = s; Car.fire(); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }
}
