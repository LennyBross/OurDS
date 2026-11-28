package com.ourds;

import android.app.Application;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                try (PrintWriter w = new PrintWriter(new FileWriter(new File(getFilesDir(), "crash.txt"), true))) {
                    w.println("---- " + new java.util.Date() + " " + t.getName());
                    e.printStackTrace(w);
                } catch (Throwable ignored) { }
                if (def != null) def.uncaughtException(t, e);
            }
        });
        Ui.init(this);
        P.seed(this);
        startAll(this);
    }

    /** Everything that runs in the background; safe to call again (each part starts once). */
    public static void startAll(Context c) {
        keepBluetooth();
        Gps.start(c);
        Obd.start(c);
        Media.start(c);
        OverlayService.start(c);
        Weather.tick(c);
        if (P.b(c, P.CONSOLE, false)) Console.start(c);
        Updater.checkLater(c);
    }

    static void keepBluetooth() {
        try { BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter(); if (a != null && !a.isEnabled()) a.enable(); } catch (Throwable ignored) { }
    }
}
