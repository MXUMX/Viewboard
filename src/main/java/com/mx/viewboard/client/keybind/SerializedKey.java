package com.mx.viewboard.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;

public record SerializedKey(InputConstants.Type type, int value) {
    public static SerializedKey fromInputKey(InputConstants.Key key) {
        return new SerializedKey(key.getType(), key.getValue());
    }

    public static SerializedKey parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return fromInputKey(InputConstants.UNKNOWN);
        }

        if (raw.startsWith("key.")) {
            try { return fromInputKey(InputConstants.getKey(raw)); }
            catch (IllegalArgumentException exception) { return fromInputKey(InputConstants.UNKNOWN); }
        }
        String[] parts = raw.split(":", 2);
        if (parts.length != 2) {
            return fromInputKey(InputConstants.UNKNOWN);
        }

        try {
            String kind = parts[0].trim().toUpperCase(Locale.ROOT);
            int value = Integer.parseInt(parts[1].trim());
            if (kind.equals("KEYSYM")) return fromInputKey(InputConstants.getKey(LegacyKeyNames.keyboard(value)));
            if (kind.equals("MOUSE")) {
                int button = switch (value) { case 0 -> InputConstants.MOUSE_BUTTON_LEFT; case 1 -> InputConstants.MOUSE_BUTTON_RIGHT; case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE; default -> value + 1; };
                return new SerializedKey(InputConstants.Type.MOUSE, button);
            }
            // Old platform-specific GLFW scan codes cannot be safely reinterpreted as SDL scan codes.
            InputConstants.Type type = InputConstants.Type.valueOf(kind);
            return new SerializedKey(type, value);
        } catch (IllegalArgumentException exception) {
            return fromInputKey(InputConstants.UNKNOWN);
        }
    }

    public InputConstants.Key toInputKey() {
        return this.type.getOrCreate(this.value);
    }

    public String asConfigString() {
        return this.toInputKey().getName();
    }

    public int mouseButtonNumber() {
        return switch (this.value) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 1;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 2;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 3;
            default -> this.value;
        };
    }

    public boolean isUnknown() {
        return this.toInputKey().equals(InputConstants.UNKNOWN);
    }

    /** Preserve native/localized names, but never show a blank or untranslated key identifier. */
    public Component displayName() {
        InputConstants.Key key = this.toInputKey();
        Component nativeName = key.getDisplayName();
        String text = nativeName.getString();
        if (!text.isBlank() && (!text.equals(key.getName()) || Language.getInstance().has(key.getName()))) {
            return nativeName;
        }

        // The input backend may return whitespace even when Minecraft has a proper localized name.
        if (Language.getInstance().has(key.getName())) {
            Component translatedName = Component.translatable(key.getName());
            if (!translatedName.getString().isBlank()) return translatedName;
        }
        String fallbackKey = "viewboard." + key.getName();
        if (Language.getInstance().has(fallbackKey)) {
            Component namedFallback = Component.translatable(fallbackKey);
            if (!namedFallback.getString().isBlank()) return namedFallback;
        }
        Component codeFallback = switch (this.type) {
            case KEYBOARD -> Component.translatable("viewboard.key.keyboard_code", this.value);
            case MOUSE -> Component.translatable("viewboard.key.mouse_code", this.mouseButtonNumber());
        };
        return codeFallback.getString().isBlank() ? Component.literal(this.asConfigString()) : codeFallback;
    }

    public String displayLabel() {
        return this.displayName().getString();
    }

}
