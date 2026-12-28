package com.aura.galeria;

import android.app.Application;

import com.aura.galeria.data.PreferencesManager;

public class AuraApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        PreferencesManager.applySavedTheme(this);
    }
}
