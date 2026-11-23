package com.mx.viewboard.client.keybind;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompactTooltipConfigTest {
    @Test
    void oldAndMissingSettingsDefaultToSeparateBindingRows() {
        for (String json : new String[] {"{}", "null", "{\"compactTooltips\":null}",
            "{\"ignoredBindings\":[\"key.example\"]}"}) {
            assertFalse(ViewBoardConfigCodec.fromJson(json).compactTooltips(), json);
        }
        var old = ViewBoardConfigCodec.fromJson("{\"ignoredBindings\":[\"key.example\"]}");
        assertTrue(old.ignoredBindings().contains("key.example"));
    }

    @Test
    void bothLayoutChoicesPersistIndependentlyOfSimpleModeAndSavedRules() {
        for (boolean compact : new boolean[] {false, true}) {
            for (boolean simple : new boolean[] {false, true}) {
                var config = ViewBoardConfigCodec.fromJson("{\"compactTooltips\":" + compact
                    + ",\"simpleMode\":" + simple + ",\"ignoredBindings\":[\"key.example\"]}");
                var restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
                assertEquals(compact, restored.compactTooltips());
                assertTrue(restored.ignoredBindings().contains("key.example"));
                assertEquals(!simple, restored.rulesEnabled());
            }
        }
    }
}
