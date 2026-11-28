package com.mx.viewboard.client.layout;

import com.mx.viewboard.client.keybind.KeyboardLayoutId;

public final class KeyboardLayoutSpec {
    private KeyboardLayoutSpec() {
    }

    public static LayoutKey resolve(KeyboardLayoutId layoutId, String slotId, String defaultKey, String defaultLabel) {
        return switch (layoutId) {
            case QWERTY -> new LayoutKey(defaultKey, defaultLabel);
            case AZERTY -> resolveAzerty(slotId, defaultKey, defaultLabel);
            case QWERTZ -> resolveQwertz(slotId, defaultKey, defaultLabel);
        };
    }

    public static boolean hasCustomSection(int customKeyCount) {
        return customKeyCount > 0;
    }

    private static LayoutKey resolveAzerty(String slotId, String defaultKey, String defaultLabel) {
        return switch (slotId) {
            case "grave" -> new LayoutKey("key.keyboard.world.2", "<");
            case "digit1" -> new LayoutKey("key.keyboard.1", "&");
            case "digit3" -> new LayoutKey("key.keyboard.3", "\"");
            case "digit4" -> new LayoutKey("key.keyboard.4", "'");
            case "digit5" -> new LayoutKey("key.keyboard.5", "(");
            case "digit6" -> new LayoutKey("key.keyboard.6", "-");
            case "digit8" -> new LayoutKey("key.keyboard.8", "_");
            case "minus" -> new LayoutKey("key.keyboard.minus", ")");
            case "q" -> new LayoutKey("key.keyboard.a", "A");
            case "w" -> new LayoutKey("key.keyboard.z", "Z");
            case "a" -> new LayoutKey("key.keyboard.q", "Q");
            case "semicolon" -> new LayoutKey("key.keyboard.m", "M");
            case "world1" -> new LayoutKey("key.keyboard.w", "W");
            case "z" -> new LayoutKey("key.keyboard.w", "W");
            case "m" -> new LayoutKey("key.keyboard.semicolon", ";");
            case "period" -> new LayoutKey("key.keyboard.period", ":");
            case "slash" -> new LayoutKey("key.keyboard.slash", "!");
            default -> new LayoutKey(defaultKey, defaultLabel);
        };
    }

    private static LayoutKey resolveQwertz(String slotId, String defaultKey, String defaultLabel) {
        return switch (slotId) {
            case "y" -> new LayoutKey("key.keyboard.z", "Z");
            case "z" -> new LayoutKey("key.keyboard.y", "Y");
            default -> new LayoutKey(defaultKey, defaultLabel);
        };
    }

    public record LayoutKey(String serializedKey, String label) {
    }
}
