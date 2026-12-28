package com.aura.galeria.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.HashSet;
import java.util.Set;

public class PreferencesManager {
    private static final String PREFS = "aura_gallery_prefs";
    private static final String KEY_FAVORITES = "favorites_uris";
    private static final String KEY_SORT = "sort_mode";
    private static final String KEY_SPAN = "grid_span";
    private static final String KEY_THEME = "theme_mode";

    public static final int SORT_NEWEST = 0;
    public static final int SORT_OLDEST = 1;
    public static final int SORT_NAME = 2;
    public static final int SORT_SIZE = 3;

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_LIGHT = 2;

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public Set<String> getFavorites() {
        return new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<>()));
    }

    public boolean isFavorite(String uri) {
        return prefs.getStringSet(KEY_FAVORITES, new HashSet<>()).contains(uri);
    }

    public boolean toggleFavorite(String uri) {
        Set<String> set = getFavorites();
        boolean nowFav;
        if (set.contains(uri)) {
            set.remove(uri);
            nowFav = false;
        } else {
            set.add(uri);
            nowFav = true;
        }
        prefs.edit().putStringSet(KEY_FAVORITES, set).apply();
        return nowFav;
    }

    public void setFavorite(String uri, boolean favorite) {
        Set<String> set = getFavorites();
        if (favorite) {
            set.add(uri);
        } else {
            set.remove(uri);
        }
        prefs.edit().putStringSet(KEY_FAVORITES, set).apply();
    }

    public int getSortMode() {
        return prefs.getInt(KEY_SORT, SORT_NEWEST);
    }

    public void setSortMode(int mode) {
        prefs.edit().putInt(KEY_SORT, mode).apply();
    }

    public int getGridSpan() {
        int span = prefs.getInt(KEY_SPAN, 3);
        if (span < 2 || span > 4) return 3;
        return span;
    }

    public void setGridSpan(int span) {
        prefs.edit().putInt(KEY_SPAN, span).apply();
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME, THEME_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME, mode).apply();
        applyTheme(mode);
    }

    public static void applySavedTheme(Context context) {
        int mode = new PreferencesManager(context).getThemeMode();
        applyTheme(mode);
    }

    public static void applyTheme(int mode) {
        switch (mode) {
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}
