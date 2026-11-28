package com.mx.viewboard;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Validate actual vanilla targets; compilation alone does not check Mixin accessors. */
final class FabricMinecraftTargetsTest {
    private Class<?> target(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft." + name, false, getClass().getClassLoader());
    }

    @Test void keyMappingAccessorsAndInputHooksMatchVanilla() throws Exception {
        Class<?> mapping = target("client.KeyMapping");
        assertEquals(Class.forName("com.mojang.blaze3d.platform.InputConstants$Key", false, getClass().getClassLoader()), mapping.getDeclaredField("key").getType());
        assertEquals(int.class, mapping.getDeclaredField("clickCount").getType());
        Set<String> methods = Arrays.stream(mapping.getDeclaredMethods()).map(Method::getName).collect(Collectors.toSet());
        assertTrue(methods.containsAll(Set.of("click", "set", "setAll")));
    }

    @Test void controlsScreenAndEntryAccessorsMatchVanilla() throws Exception {
        var controls = target("client.gui.screens.options.controls.KeyBindsScreen");
        assertNotNull(controls.getDeclaredField("selectedKey"));
        assertNotNull(controls.getDeclaredField("keyBindsList"));
        var entry = target("client.gui.screens.options.controls.KeyBindsList$KeyEntry");
        for (String name : Set.of("name", "key", "changeButton", "resetButton", "hasCollision")) {
            assertNotNull(entry.getDeclaredField(name), "Missing row accessor: " + name);
        }
    }

    @Test void listGeometryAndPopupHooksMatchVanilla() throws Exception {
        var list = target("client.gui.components.AbstractSelectionList");
        for (String name : Set.of("getRowTop", "getRowBottom")) assertNotNull(list.getDeclaredMethod(name, int.class));
        assertNotNull(list.getDeclaredMethod("getRowLeft"));
        var tooltip = target("client.gui.components.Tooltip");
        assertTrue(Arrays.stream(tooltip.getDeclaredMethods()).anyMatch(m -> m.getName().equals("toCharSequence")));
        var mouse = target("client.MouseHandler");
        assertTrue(Arrays.stream(mouse.getDeclaredMethods()).anyMatch(m -> m.getName().equals("onScroll")));
    }
}
