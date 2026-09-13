package com.mx.viewboard.client.keybind;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeatureConfigTest {
    @Test
    void allFeatureCombinationsRespectExplicitOverrides() {
        String[] modes = {"default", "enabled", "disabled"};
        for (boolean simple : new boolean[] {false, true}) {
            for (String ignore : modes) {
                for (String groups : modes) {
                    for (String width : modes) {
                        String json = "{\"simpleMode\":" + simple
                            + ",\"ignoreFeature\":\"" + ignore
                            + "\",\"keybindGroupsFeature\":\"" + groups
                            + "\",\"controlsListWidthFeature\":\"" + width + "\"}";
                        ViewBoardClientConfig config = ViewBoardConfigCodec.fromJson(json);
                        assertEquals(expected(ignore, simple), config.ignoreEnabled(), json);
                        assertEquals(expected(groups, simple), config.groupsEnabled(), json);
                        assertEquals(expected(width, simple), config.controlsListWidthEnabled(), json);
                        assertEquals(config.ignoreEnabled() || config.groupsEnabled(), config.rulesEnabled());
                        ViewBoardClientConfig restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
                        assertEquals(config.ignoreEnabled(), restored.ignoreEnabled());
                        assertEquals(config.groupsEnabled(), restored.groupsEnabled());
                        assertEquals(config.controlsListWidthEnabled(), restored.controlsListWidthEnabled());
                    }
                }
            }
        }
    }

    @Test
    void legacyConfigKeepsAllFeaturesAndStoredChoices() {
        ViewBoardClientConfig config = ViewBoardConfigCodec.fromJson(
            "{\"controlsListWidthMode\":\"VERY_LARGE\",\"ignoredBindings\":[\"key.test\"]}");
        assertTrue(config.ignoreEnabled());
        assertTrue(config.groupsEnabled());
        assertTrue(config.controlsListWidthEnabled());
        assertEquals(ControlsListWidthMode.VERY_LARGE, config.controlsListWidthMode());
        assertTrue(config.ignoredBindings().contains("key.test"));
    }

    @Test
    void missingNullAndUnknownModesFollowPreset() {
        for (boolean simple : new boolean[] {false, true}) {
            ViewBoardClientConfig config = ViewBoardConfigCodec.fromJson(
                "{\"simpleMode\":" + simple + ",\"ignoreFeature\":null,\"keybindGroupsFeature\":\"unknown\"}");
            assertEquals(!simple, config.ignoreEnabled());
            assertEquals(!simple, config.groupsEnabled());
            assertEquals(!simple, config.controlsListWidthEnabled());
        }
    }

    @Test
    void disabledFeaturesPreserveSavedDataAndSuspensionAcrossRestarts() {
        ViewBoardClientConfig config = ViewBoardConfigCodec.fromJson("{\"simpleMode\":true}");
        config.ignoredBindings().add("key.ignored");
        config.setControlsListWidthMode(ControlsListWidthMode.VERY_LARGE);
        KeybindGroupConfig group = new KeybindGroupConfig("group-a", "Alpha", "KEYSYM:65");
        KeybindMemberConfig member = new KeybindMemberConfig("key.member", "KEYSYM:66", "NONE");
        member.setSuspended(true);
        group.members().add(member);
        config.groups().add(group);
        ViewBoardClientConfig restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
        assertFalse(restored.rulesEnabled());
        assertFalse(restored.controlsListWidthEnabled());
        assertTrue(restored.ignoredBindings().contains("key.ignored"));
        assertEquals(ControlsListWidthMode.VERY_LARGE, restored.controlsListWidthMode());
        assertTrue(restored.groups().get(0).members().get(0).suspended());
        assertEquals("KEYSYM:66", restored.groups().get(0).members().get(0).originalKey());
    }

    private static boolean expected(String mode, boolean simple) {
        return mode.equals("enabled") || (mode.equals("default") && !simple);
    }
}
