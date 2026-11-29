package com.mx.viewboard.client.keybind;

import java.util.Map;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GroupConfigTransitionTest {
    private static final BiFunction<String, String, GroupConfigTransition.Binding> NORMALIZE =
        (key, modifier) -> new GroupConfigTransition.Binding(key, modifier == null ? "NONE" : modifier);
    private GroupConfigTransition.Binding binding(String key) { return NORMALIZE.apply(key, "NONE"); }
    private ViewBoardClientConfig config(String trigger, String original) {
        var config = new ViewBoardClientConfig(); var group = new KeybindGroupConfig("a", "Alpha", trigger, "NONE");
        group.members().add(new KeybindMemberConfig("key.jump", original, "NONE")); config.groups().add(group); return config;
    }
    private KeybindMemberConfig member(ViewBoardClientConfig config) { return config.groups().get(0).members().get(0); }

    @Test void removingAGroupRestoresOnlyKeysStillOwnedByIt() {
        var previous = config("B", "A");
        var removed = GroupConfigTransition.reconcile(previous, new ViewBoardClientConfig(), Map.of("key.jump", binding("B")), NORMALIZE);
        assertEquals(binding("A"), removed.bindings().get("key.jump"));
        var externallyEdited = GroupConfigTransition.reconcile(previous, new ViewBoardClientConfig(), Map.of("key.jump", binding("C")), NORMALIZE);
        assertTrue(externallyEdited.bindings().isEmpty());
    }

    @Test void changingATriggerPreservesExplicitlyEditedRestoreBindings() {
        var next = config("C", "Z");
        var result = GroupConfigTransition.reconcile(config("B", "A"), next, Map.of("key.jump", binding("B")), NORMALIZE);
        assertEquals(binding("C"), result.bindings().get("key.jump"));
        assertEquals("Z", member(next).originalKey());
    }

    @Test void disablingAndReenablingGroupsPreservesEditsMadeWhileDisabled() {
        var previous = config("B", "A");
        var disabled = ViewBoardConfigCodec.fromJson(ViewBoardConfigCodec.toJson(previous).replace("\"keybindGroupsFeature\": \"default\"", "\"keybindGroupsFeature\": \"disabled\""));
        var stop = GroupConfigTransition.reconcile(previous, disabled, Map.of("key.jump", binding("B")), NORMALIZE);
        assertEquals(binding("A"), stop.bindings().get("key.jump")); assertTrue(member(disabled).suspended());
        var enabled = config("B", "A");
        var resume = GroupConfigTransition.reconcile(disabled, enabled, Map.of("key.jump", binding("C")), NORMALIZE);
        assertEquals(binding("B"), resume.bindings().get("key.jump")); assertEquals("C", member(enabled).originalKey());
        assertFalse(member(enabled).suspended()); assertTrue(resume.configChanged());
    }

    @Test void unrelatedSettingsDoNotRebindKeysAndNewGroupsHonorTheirRestoreKey() {
        var unchanged = GroupConfigTransition.reconcile(config("B", "A"), config("B", "A"), Map.of("key.jump", binding("B")), NORMALIZE);
        assertTrue(unchanged.bindings().isEmpty()); assertFalse(unchanged.configChanged());
        var next = config("B", "Z");
        var added = GroupConfigTransition.reconcile(new ViewBoardClientConfig(), next, Map.of("key.jump", binding("A")), NORMALIZE);
        assertEquals(binding("B"), added.bindings().get("key.jump")); assertEquals("Z", member(next).originalKey());
    }

    @Test void unavailableBindingsRemainSuspendedUntilTheyCanBeResolved() {
        var old = config("B", "A"); member(old).setSuspended(true);
        var next = config("B", "A");
        var result = GroupConfigTransition.reconcile(old, next, Map.of(), NORMALIZE);
        assertTrue(result.bindings().isEmpty()); assertTrue(member(next).suspended());
    }

    @Test void restoresNativeModifierAlongsideTheOriginalKey() {
        var old = config("B", "A"); old.groups().get(0).setTriggerModifier("SHIFT"); member(old).setOriginalModifier("CONTROL");
        var result = GroupConfigTransition.reconcile(old, new ViewBoardClientConfig(), Map.of("key.jump", NORMALIZE.apply("B", "SHIFT")), NORMALIZE);
        assertEquals(NORMALIZE.apply("A", "CONTROL"), result.bindings().get("key.jump"));
    }
}
