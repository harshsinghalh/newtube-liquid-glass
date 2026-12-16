package com.newtube.mobile.player;

import java.util.Locale;

/** YouTube may return a language tag, or a human-readable label in a generated manifest. */
public final class TrackLocale {
    private TrackLocale() {}

    public static boolean matches(String value, Locale locale) {
        if (value == null || locale.getLanguage().isEmpty()) return false;
        String label = value.trim().replace("*", "");
        int suffix = label.indexOf(" (");
        if (suffix >= 0) label = label.substring(0, suffix);
        String code = label.replace('_', '-');
        int dash = code.indexOf('-');
        return (dash < 0 ? code : code.substring(0, dash)).equalsIgnoreCase(locale.getLanguage())
                || label.equalsIgnoreCase(locale.getDisplayLanguage(Locale.ENGLISH))
                || label.equalsIgnoreCase(locale.getDisplayLanguage(locale))
                || label.equalsIgnoreCase(locale.getDisplayLanguage(Locale.getDefault()));
    }
}
