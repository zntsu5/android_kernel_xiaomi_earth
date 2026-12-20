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
