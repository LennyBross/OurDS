package com.ourds;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** A small in-memory log the console can show. */
public final class Log {
    private Log() {}
    static final ArrayDeque<String> q = new ArrayDeque<>();
    static final SimpleDateFormat F = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    public static void w(String s) {
        android.util.Log.i("OurDS", s);
        synchronized (q) { q.addLast(F.format(new Date()) + " " + s); while (q.size() > 300) q.removeFirst(); }
    }

    public static String dump() {
        StringBuilder b = new StringBuilder();
        synchronized (q) { for (String s : q) b.append(s).append('\n'); }
        return b.toString();
    }
}
