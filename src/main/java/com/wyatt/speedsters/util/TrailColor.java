package com.wyatt.speedsters.util;

import org.bukkit.Color;

import java.util.Locale;

/** Selectable lightning-trail palettes. */
public enum TrailColor {

    GOLD(255, 200, 40),
    CRIMSON(220, 30, 30),
    AZURE(60, 160, 255),
    VIOLET(170, 60, 255),
    EMERALD(50, 220, 120),
    FROST(180, 240, 255),
    VOID(90, 20, 140),
    BLAZE(255, 120, 20);

    private final Color color;

    TrailColor(int r, int g, int b) {
        this.color = Color.fromRGB(r, g, b);
    }

    public Color color() {
        return color;
    }

    public static TrailColor byName(String name) {
        if (name == null) {
            return GOLD;
        }
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return GOLD;
        }
    }
}
