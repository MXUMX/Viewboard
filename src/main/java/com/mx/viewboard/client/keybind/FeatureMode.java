package com.mx.viewboard.client.keybind;

import java.util.Locale;

/** An explicit feature choice overrides the Simple Mode preset. */
public enum FeatureMode {
    DEFAULT, ENABLED, DISABLED;

    public static boolean resolve(String value, boolean simpleMode) {
        FeatureMode mode = value == null ? DEFAULT : switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "enabled" -> ENABLED;
            case "disabled" -> DISABLED;
            default -> DEFAULT;
        };
        return switch (mode) {
            case ENABLED -> true;
            case DISABLED -> false;
            case DEFAULT -> !simpleMode;
        };
    }
}
