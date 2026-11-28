package com.ourds;

/** Colours for night and day. */
public final class Pal {
    public final boolean night;
    public final int glass, glassLine, text, dim, accent, warn, chip, pp, ppText;

    private Pal(boolean n) {
        night = n;
        glass = n ? 0x9E10151D : 0xB3FFFFFF;   // see-through glass over the map
        glassLine = n ? 0x29FFFFFF : 0xBFFFFFFF;
        text = n ? 0xFFFFFFFF : 0xFF111111;
        dim = n ? 0xA6FFFFFF : 0x99111111;
        accent = 0xFF2D8CFF;
        warn = 0xFFF5B041;
        chip = n ? 0x26FFFFFF : 0x14000000;
        pp = n ? 0xFFFFFFFF : 0xFF111111;
        ppText = n ? 0xFF111111 : 0xFFFFFFFF;
    }

    static final Pal NIGHT = new Pal(true), DAY = new Pal(false);
    public static Pal of(boolean night) { return night ? NIGHT : DAY; }
}
