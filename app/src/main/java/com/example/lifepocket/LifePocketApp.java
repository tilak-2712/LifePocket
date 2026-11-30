package com.example.lifepocket;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.lifepocket.util.Prefs;

public class LifePocketApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(Prefs.getTheme(this));
    }
}
