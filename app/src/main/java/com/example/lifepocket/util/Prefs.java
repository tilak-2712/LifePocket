package com.example.lifepocket.util;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

public final class Prefs {
    private static final String NAME = "lifepocket_prefs";
    private static final String KEY_ONBOARDED = "onboarded";
    private static final String KEY_THEME = "theme_mode";

    private Prefs() {}

    public static boolean isOnboarded(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(KEY_ONBOARDED, false);
    }

    public static void setOnboarded(Context c, boolean value) {
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_ONBOARDED, value).apply();
    }

    /** One of AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM / _NO / _YES. */
    public static int getTheme(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
                .getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static void setTheme(Context c, int mode) {
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, mode).apply();
    }
}
