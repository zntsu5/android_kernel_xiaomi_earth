package com.ghost.keys;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    public static final String NAME = "ghost_prefs";

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_LIGHT = 2;

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int keyHeightDp(Context c) {
        return get(c).getInt("key_h", 46);
    }

    public static int theme(Context c) {
        return get(c).getInt("theme", THEME_SYSTEM);
    }

    public static boolean haptics(Context c) {
        return get(c).getBoolean("haptics", true);
    }

    public static boolean sound(Context c) {
        return get(c).getBoolean("sound", false);
    }

    public static boolean autoCap(Context c) {
        return get(c).getBoolean("autocap", true);
    }

    public static boolean bubble(Context c) {
        return get(c).getBoolean("bubble", true);
    }

    public static boolean suggestions(Context c) {
        return get(c).getBoolean("suggestions", true);
    }

    public static boolean glide(Context c) {
        return get(c).getBoolean("glide", true);
    }

    public static boolean swipeLang(Context c) {
        return get(c).getBoolean("swipe_lang", true);
    }

    public static boolean borders(Context c) {
        return get(c).getBoolean("borders", false);
    }

    public static boolean numbers(Context c) {
        return get(c).getBoolean("numbers", true);
    }

    public static int radius(Context c) {
        return get(c).getInt("radius", 9);
    }

    public static int gapDp(Context c) {
        return get(c).getInt("gap", 4);
    }

    public static int labelSize(Context c) {
        return get(c).getInt("label_size", 19);
    }

    public static int hapticMs(Context c) {
        return get(c).getInt("haptic_ms", 16);
    }

    public static int longPressMs(Context c) {
        return get(c).getInt("long_press", 380);
    }

    public static int accent(Context c) {
        return get(c).getInt("accent", 0xFF8B7CF6);
    }

    public static void set(Context c, String key, int value) {
        get(c).edit().putInt(key, value).apply();
    }

    public static void set(Context c, String key, boolean value) {
        get(c).edit().putBoolean(key, value).apply();
    }
}
