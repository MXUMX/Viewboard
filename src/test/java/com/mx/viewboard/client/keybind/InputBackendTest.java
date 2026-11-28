package com.mx.viewboard.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.mx.viewboard.client.layout.KeyboardLayout;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class InputBackendTest {
    @Test void modifiersUseTheNativeKeyboardBackendOnBothSides() {
        for (var side : java.util.List.of("left", "right")) {
            assertTrue(KeyModifier.SHIFT.matches(InputConstants.getKey("key.keyboard." + side + ".shift")));
            assertTrue(KeyModifier.CONTROL.matches(InputConstants.getKey("key.keyboard." + side + ".control")));
            assertTrue(KeyModifier.ALT.matches(InputConstants.getKey("key.keyboard." + side + ".alt")));
        }
        assertFalse(KeyModifier.isKeyCodeModifier(InputConstants.getKey("key.keyboard.a")));
        assertFalse(KeyModifier.NONE.matches(InputConstants.getKey("key.keyboard.left.shift")));
    }

    @Test void oldKeyboardCodesMigrateByPhysicalKeyIdentity() {
        var a = SerializedKey.parse("KEYSYM:65");
        assertEquals(InputConstants.KEY_A, a.value());
        assertEquals(InputConstants.Type.KEYBOARD, a.type());
        assertEquals("key.keyboard.a", a.asConfigString());
        assertEquals(100, SerializedKey.parse("KEYSYM:161").value());
        assertEquals(99, SerializedKey.parse("KEYSYM:330").value());
    }

    @Test void oldMouseCodesPreserveRightAndMiddleClick() {
        assertEquals(InputConstants.MOUSE_BUTTON_LEFT, SerializedKey.parse("MOUSE:0").value());
        assertEquals(InputConstants.MOUSE_BUTTON_RIGHT, SerializedKey.parse("MOUSE:1").value());
        assertEquals(InputConstants.MOUSE_BUTTON_MIDDLE, SerializedKey.parse("MOUSE:2").value());
        for (int i = 0; i < 8; i++) {
            var migrated = SerializedKey.parse("MOUSE:" + i);
            assertEquals(migrated, SerializedKey.parse(migrated.asConfigString()));
            assertEquals(i + 1, migrated.mouseButtonNumber());
        }
    }

    @Test void layoutsUseNativeKeysAndKeepMouseTilesDistinct() {
        for (var layout : KeyboardLayoutId.values()) {
            var model = KeyboardLayout.build(layout, java.util.List.of());
            assertTrue(model.keys().stream().noneMatch(k -> k.key().isUnknown()));
            assertEquals(5, model.keys().stream().filter(k -> k.key().type() == InputConstants.Type.MOUSE)
                .map(k -> k.key()).distinct().count());
            assertEquals(InputConstants.MOUSE_BUTTON_RIGHT, model.keys().stream().filter(k -> k.id().equals("mouse-right")).findFirst().orElseThrow().key().value());
            for (var key : model.keys()) assertEquals(key.key(), SerializedKey.parse(key.key().asConfigString()));
        }
    }
}
