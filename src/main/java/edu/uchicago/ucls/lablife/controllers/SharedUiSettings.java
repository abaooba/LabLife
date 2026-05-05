package edu.uchicago.ucls.lablife.controllers;

import java.util.prefs.Preferences;

public final class SharedUiSettings {

    private static final Preferences PREFS = Preferences.userRoot().node("edu/uchicago/ucls/lablife/ui");
    private static final String KEY_ACCENT = "accentColor";
    private static final String KEY_FONT_SIZE = "fontSize";

    private SharedUiSettings() {}

    public static String getAccentColor(String defaultValue) {
        return PREFS.get(KEY_ACCENT, defaultValue);
    }

    public static void setAccentColor(String value) {
        if (value != null && !value.isBlank()) {
            PREFS.put(KEY_ACCENT, value);
        }
    }

    public static int getFontSize(int defaultValue) {
        return PREFS.getInt(KEY_FONT_SIZE, defaultValue);
    }

    public static void setFontSize(int value) {
        PREFS.putInt(KEY_FONT_SIZE, value);
    }
}
