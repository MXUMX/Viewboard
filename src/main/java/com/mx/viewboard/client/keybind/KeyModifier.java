package com.mx.viewboard.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public enum KeyModifier {
    NONE("", "key.keyboard.unknown", "key.keyboard.unknown"),
    SHIFT("Shift", "key.keyboard.left.shift", "key.keyboard.right.shift"),
    CONTROL("Control", "key.keyboard.left.control", "key.keyboard.right.control"),
    ALT("Alt", "key.keyboard.left.alt", "key.keyboard.right.alt");

    public static final KeyModifier[] MODIFIER_VALUES = {SHIFT, CONTROL, ALT};

    private final String displayName;
    private final String leftKey;
    private final String rightKey;

    KeyModifier(String displayName, String leftKey, String rightKey) {
        this.displayName = displayName;
        this.leftKey = leftKey;
        this.rightKey = rightKey;
    }

    public static boolean isKeyCodeModifier(InputConstants.Key key) {
        for (KeyModifier modifier : MODIFIER_VALUES) {
            if (modifier.matches(key)) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(InputConstants.Key key) {
        if (this == NONE || key == null || key.getType() != InputConstants.Type.KEYBOARD) {
            return false;
        }
        int value = key.getValue();
        return value == InputConstants.getKey(this.leftKey).getValue() || value == InputConstants.getKey(this.rightKey).getValue();
    }

    public boolean isActive(InputConstants.Key ignoredPrimaryKey) {
        if (this == NONE) {
            return true;
        }
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null
            && minecraft.getWindow() != null
            && (InputConstants.isKeyDown(InputConstants.getKey(this.leftKey).getValue())
                || InputConstants.isKeyDown(InputConstants.getKey(this.rightKey).getValue()));
    }

    public Component getCombinedName(InputConstants.Key key, Supplier<Component> keyName) {
        return this == NONE
            ? keyName.get()
            : Component.literal(this.displayName + " + ").append(keyName.get());
    }
}
