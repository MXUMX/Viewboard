package com.mx.viewboard.client.keybind;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/** Reconcile disk edits against actual bindings, without depending on a loader's input API. */
public final class GroupConfigTransition {
    private GroupConfigTransition() {}
    public record Binding(String key, String modifier) {}
    public record Result(Map<String, Binding> bindings, boolean configChanged) {}
    private record Owner(KeybindGroupConfig group, KeybindMemberConfig member) {}

    public static Result reconcile(ViewBoardClientConfig previous, ViewBoardClientConfig next,
                                   Map<String, Binding> current,
                                   BiFunction<String, String, Binding> normalize) {
        Map<String, Owner> owners = new LinkedHashMap<>();
        Map<String, Binding> desired = new LinkedHashMap<>();
        for (var group : previous.groups()) {
            var trigger = normalize.apply(group.triggerKey(), group.triggerModifier());
            for (var member : group.members()) {
                owners.put(member.keybindId(), new Owner(group, member));
                if (previous.groupsEnabled() && !member.suspended()
                    && Objects.equals(current.get(member.keybindId()), trigger)) {
                    desired.put(member.keybindId(), normalize.apply(member.originalKey(), member.originalModifier()));
                }
            }
        }
        boolean changed = false;
        for (var group : next.groups()) {
            var trigger = normalize.apply(group.triggerKey(), group.triggerModifier());
            for (var member : group.members()) {
                var actual = current.get(member.keybindId());
                var owner = owners.get(member.keybindId());
                if (next.groupsEnabled() && actual != null && owner != null) {
                    var original = normalize.apply(owner.member.originalKey(), owner.member.originalModifier());
                    var oldTrigger = normalize.apply(owner.group.triggerKey(), owner.group.triggerModifier());
                    boolean editedOutsideGroup = !previous.groupsEnabled() || owner.member.suspended() || !actual.equals(oldTrigger);
                    if (editedOutsideGroup && original.equals(normalize.apply(member.originalKey(), member.originalModifier()))
                        && !actual.equals(original)) {
                        member.setOriginalKey(actual.key());
                        member.setOriginalModifier(actual.modifier());
                        changed = true;
                    }
                }
                boolean suspended = !next.groupsEnabled()
                    || (actual == null && owner != null && owner.member.suspended());
                if (member.suspended() != suspended) {
                    member.setSuspended(suspended);
                    changed = true;
                }
                if (next.groupsEnabled() && actual != null) desired.put(member.keybindId(), trigger);
            }
        }
        desired.entrySet().removeIf(entry -> !current.containsKey(entry.getKey())
            || Objects.equals(entry.getValue(), current.get(entry.getKey())));
        return new Result(Map.copyOf(desired), changed);
    }
}
