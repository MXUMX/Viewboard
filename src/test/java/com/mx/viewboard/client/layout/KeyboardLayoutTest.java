package com.mx.viewboard.client.layout;

import com.mx.viewboard.client.keybind.KeyboardLayoutId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyboardLayoutTest {
    @Test
    void layoutSwitchRemapsAlphabetPositions() {
        KeyboardLayoutSpec.LayoutKey azertyQSlot = KeyboardLayoutSpec.resolve(KeyboardLayoutId.AZERTY, "q", "key.keyboard.q", "Q");
        KeyboardLayoutSpec.LayoutKey azertyASlot = KeyboardLayoutSpec.resolve(KeyboardLayoutId.AZERTY, "a", "key.keyboard.a", "A");
        KeyboardLayoutSpec.LayoutKey qwertzYSlot = KeyboardLayoutSpec.resolve(KeyboardLayoutId.QWERTZ, "y", "key.keyboard.y", "Y");

        assertEquals("key.keyboard.a", azertyQSlot.serializedKey());
        assertEquals("key.keyboard.q", azertyASlot.serializedKey());
        assertEquals("key.keyboard.z", qwertzYSlot.serializedKey());
    }

    @Test
    void customKeysAreAddedAsVisualElements() {
        assertTrue(KeyboardLayoutSpec.hasCustomSection(1));
    }
}
