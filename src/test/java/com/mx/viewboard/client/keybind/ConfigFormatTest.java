package com.mx.viewboard.client.keybind;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigFormatTest {
    @Test void malformedRootStillUsesTheConfigStoresParseErrorRecovery() {
        assertThrows(com.google.gson.JsonParseException.class, () -> ViewBoardConfigCodec.fromJson("[]"));
        assertThrows(com.google.gson.JsonParseException.class, () -> ViewBoardConfigCodec.fromJson("true"));
    }

    @Test void generatedConfigHasShortHintsAndOneFeatureSectionAtTheBottom() {
        var root = JsonParser.parseString(ViewBoardConfigCodec.toJson(new ViewBoardClientConfig())).getAsJsonObject();
        var keys = new ArrayList<>(root.keySet());
        assertEquals("features", keys.get(keys.size() - 1));
        for (String key : new String[] {"simpleMode", "compactTooltips", "showControlsRowButtons"}) {
            assertTrue(root.has(key));
            assertTrue(root.get("_" + key).getAsString().length() < 100);
            assertFalse(root.get("_" + key).getAsString().contains("\n"));
        }
        var features = root.getAsJsonObject("features");
        for (String key : new String[] {"ignoreFeature", "keybindGroupsFeature", "controlsListWidthFeature"}) {
            assertFalse(root.has(key));
            assertEquals("default", features.get(key).getAsString());
            assertTrue(features.get("_" + key).getAsString().length() < 100);
        }
    }

    @Test void oldFlatConfigsMigrateWithoutLosingSettingsOrSavedRules() {
        var config = ViewBoardConfigCodec.fromJson("{\"simpleMode\":true,\"compactTooltips\":true,"
            + "\"showControlsRowButtons\":false,\"ignoreFeature\":\"enabled\","
            + "\"keybindGroupsFeature\":\"disabled\",\"controlsListWidthFeature\":\"enabled\","
            + "\"ignoredBindings\":[\"key.example\"],\"ignoredCategories\":[]}");
        var restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
        assertTrue(restored.ignoreEnabled());
        assertFalse(restored.groupsEnabled());
        assertTrue(restored.controlsListWidthEnabled());
        assertTrue(restored.compactTooltips());
        assertFalse(restored.controlsRowButtonsVisible());
        assertTrue(restored.ignoredBindings().contains("key.example"));
        assertFalse(restored.bindingIgnored("key.debug", "minecraft:debug"));
    }

    @Test void nestedChoicesOverrideLegacyFieldsWithoutResettingOtherChoices() {
        var config = ViewBoardConfigCodec.fromJson("{\"simpleMode\":true,"
            + "\"ignoreFeature\":\"disabled\",\"keybindGroupsFeature\":\"enabled\","
            + "\"features\":{\"_help\":\"ignored metadata\",\"ignoreFeature\":\"enabled\","
            + "\"controlsListWidthFeature\":\"disabled\"}}");
        assertTrue(config.ignoreEnabled());
        assertTrue(config.groupsEnabled());
        assertFalse(config.controlsListWidthEnabled());
        var restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
        assertTrue(restored.ignoreEnabled());
        assertTrue(restored.groupsEnabled());
        assertFalse(restored.controlsListWidthEnabled());
    }
}
