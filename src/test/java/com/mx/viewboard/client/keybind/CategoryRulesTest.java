package com.mx.viewboard.client.keybind;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CategoryRulesTest {
    public record ModernCategory(String id) {}

    @Test void modernCategoryIdentityAndLabelDoNotUseItsDebugString() {
        assertEquals("minecraft:debug", KeybindCategories.id(new ModernCategory("minecraft:debug")));
        assertEquals("key.category.minecraft.debug", KeybindCategories.translationKey("minecraft:debug"));
        assertEquals("key.categories.movement", KeybindCategories.id("key.categories.movement"));
        assertEquals("key.categories.movement", KeybindCategories.translationKey("key.categories.movement"));
    }

    @Test void debugIsIgnoredByDefaultIncludingWhenLoadingAnOlderConfig() {
        for (ViewBoardClientConfig config : List.of(new ViewBoardClientConfig(), ViewBoardConfigCodec.fromJson("{}"))) {
            assertTrue(config.bindingIgnored("key.debug.clear", "minecraft:debug"));
            assertFalse(config.bindingIgnored("key.mod.debug", "example:debug"));
            assertFalse(config.bindingIgnored("key.forward", "key.categories.movement"));
        }
    }

    @Test void individualOverridesAndSectionChangesSurviveReloads() {
        var config = new ViewBoardClientConfig();
        config.setBindingIgnored("key.debug.clear", "minecraft:debug", false);
        var restored = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config));
        assertFalse(restored.bindingIgnored("key.debug.clear", "minecraft:debug"));
        assertTrue(restored.bindingIgnored("key.debug.other", "minecraft:debug"));
        restored.setCategoryIgnored("minecraft:debug", List.of("key.debug.clear", "key.debug.other"), true);
        assertTrue(restored.bindingIgnored("key.debug.clear", "minecraft:debug"));
        restored.setCategoryIgnored("minecraft:debug", List.of("key.debug.clear", "key.debug.other"), false);
        assertFalse(ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(restored))
            .bindingIgnored("key.debug.other", "minecraft:debug"));
    }

    @Test void bulkChangesLeaveOtherSectionsAloneAndRespectFeatureSwitch() {
        var config = new ViewBoardClientConfig();
        config.setBindingIgnored("key.example", "example:tools", true);
        config.setCategoryIgnored("minecraft:debug", List.of("key.debug"), false);
        assertTrue(config.bindingIgnored("key.example", "example:tools"));
        var simple = ViewBoardConfigCodec.fromJson("{\"simpleMode\":true}");
        assertFalse(simple.bindingIgnored("key.debug", "minecraft:debug"));
    }

    @Test void rowButtonsCanBeHiddenWithoutDisablingRulesOrGroups() {
        assertTrue(new ViewBoardClientConfig().controlsRowButtonsVisible());
        var config = ViewBoardConfigCodec.fromJson("{\"showControlsRowButtons\":false}");
        assertFalse(config.controlsRowButtonsVisible());
        assertTrue(config.ignoreEnabled());
        assertTrue(config.groupsEnabled());
        assertFalse(ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(config)).controlsRowButtonsVisible());
    }
}
