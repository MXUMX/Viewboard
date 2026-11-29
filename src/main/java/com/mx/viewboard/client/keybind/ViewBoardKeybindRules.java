package com.mx.viewboard.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.mx.viewboard.client.mixin.KeyMappingAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ViewBoardKeybindRules {
    private static final ViewBoardKeybindRules INSTANCE = new ViewBoardKeybindRules();

    private ViewBoardClientConfig config = new ViewBoardClientConfig();
    private boolean loaded;
    private boolean syncInProgress;
    private int batchDepth;

    private ViewBoardKeybindRules() {
    }

    public static ViewBoardKeybindRules getInstance() {
        return INSTANCE;
    }

    public void ensureLoaded() {
        if (this.loaded) {
            return;
        }

        this.config = ViewBoardConfigStore.load();
        this.loaded = true;
    }

    public boolean reloadConfigIfChanged() {
        this.ensureLoaded();
        var updated = ViewBoardConfigStore.poll();
        if (updated.isEmpty()) return false;
        var next = updated.get();
        Map<String, KeyMapping> mappings = new LinkedHashMap<>();
        Map<String, GroupConfigTransition.Binding> current = new LinkedHashMap<>();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            mappings.putIfAbsent(mapping.getName(), mapping);
            current.putIfAbsent(mapping.getName(), new GroupConfigTransition.Binding(SerializedKey.fromInputKey(currentKey(mapping)).asConfigString(), KeyModifier.NONE.name()));
        }
        var transition = GroupConfigTransition.reconcile(this.config, next, current,
            (key, modifier) -> new GroupConfigTransition.Binding(SerializedKey.parse(key).asConfigString(), parseModifier(modifier).name()));
        this.config = next;
        transition.bindings().forEach((id, binding) -> {
            KeyMapping mapping = mappings.get(id);
            mapping.setKey(SerializedKey.parse(binding.key()).toInputKey());
        });
        if (!transition.bindings().isEmpty()) {
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        }
        if (transition.configChanged()) ViewBoardConfigStore.save(this.config);
        return true;
    }

    public ViewBoardClientConfig config() {
        this.ensureLoaded();
        return this.config;
    }

    public KeyboardLayoutId selectedLayout() {
        return this.config().selectedLayout();
    }

    public void cycleLayout() {
        KeyboardLayoutId next = this.selectedLayout().next();
        this.config.setSelectedLayout(next);
        this.save();
    }

    public ControlsListWidthMode controlsListWidthMode() {
        return this.config().controlsListWidthEnabled() ? this.config.controlsListWidthMode() : ControlsListWidthMode.DEFAULT;
    }

    public void cycleControlsListWidthMode() {
        if (!this.config().controlsListWidthEnabled()) {
            return;
        }
        this.config().setControlsListWidthMode(this.controlsListWidthMode().next());
        this.save();
    }

    public boolean isIgnored(KeyMapping mapping) {
        return this.config().bindingIgnored(mapping.getName(), categoryString(mapping));
    }

    public void setIgnored(KeyMapping mapping, boolean ignored) {
        if (!this.config().ignoreEnabled()) {
            return;
        }
        this.config.setBindingIgnored(mapping.getName(), categoryString(mapping), ignored);
        this.save();
    }

    public static Component categoryLabel(String category) {
        return Component.translatable(KeybindCategories.translationKey(category));
    }

    public List<KeyMapping> categoryMappings(String category) {
        return java.util.Arrays.stream(Minecraft.getInstance().options.keyMappings)
            .filter(mapping -> categoryString(mapping).equals(category)).toList();
    }

    public boolean categoryIgnored(String category) {
        var mappings = this.categoryMappings(category);
        return !mappings.isEmpty() && mappings.stream().allMatch(this::isIgnored);
    }

    public void setCategoryIgnored(String category, boolean ignored) {
        if (!this.config().ignoreEnabled()) return;
        this.config.setCategoryIgnored(category, this.categoryMappings(category).stream().map(KeyMapping::getName).toList(), ignored);
        this.save();
    }

    public void assignCategoryToGroup(String category, String groupId) {
        if (!this.config().groupsEnabled()) return;
        this.batchDepth++;
        try {
            for (KeyMapping mapping : this.categoryMappings(category)) {
                if (groupId == null) this.removeFromGroup(mapping);
                else if (this.groupFor(mapping).map(group -> !group.id().equals(groupId)).orElse(true))
                    this.assignToGroup(mapping, groupId);
            }
        } finally {
            this.batchDepth--;
            this.save();
        }
    }

    public Optional<KeybindGroupConfig> groupFor(KeyMapping mapping) {
        if (!this.config().groupsEnabled()) {
            return Optional.empty();
        }
        this.ensureLoaded();
        return this.config.groups().stream()
            .filter(group -> group.members().stream().anyMatch(member -> member.keybindId().equals(mapping.getName())))
            .findFirst();
    }

    public List<KeybindGroupConfig> groups() {
        this.ensureLoaded();
        return this.config.groupsEnabled() ? this.config.groups() : List.of();
    }

    public KeybindGroupConfig createGroup(String baseName, SerializedKey triggerKey) {
        return this.createGroup(baseName, triggerKey, KeyModifier.NONE);
    }

    public KeybindGroupConfig createGroup(String baseName, SerializedKey triggerKey, KeyModifier triggerModifier) {
        if (!this.config().groupsEnabled()) {
            throw new IllegalStateException("Keybind groups are disabled");
        }
        this.ensureLoaded();
        String suffix = Integer.toHexString(UUID.randomUUID().hashCode()).toLowerCase(Locale.ROOT);
        String groupId = "group-" + suffix;
        KeybindGroupConfig group = new KeybindGroupConfig(groupId, baseName, triggerKey.asConfigString(), safeModifier(triggerModifier).name());
        this.config.groups().add(group);
        this.save();
        return group;
    }

    public void deleteGroup(String groupId) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.ensureLoaded();
        KeybindGroupConfig group = this.findGroup(groupId).orElse(null);
        if (group == null) {
            return;
        }

        for (KeybindMemberConfig member : List.copyOf(group.members())) {
            KeyMapping mapping = this.resolveKeyMapping(member.keybindId()).orElse(null);
            if (mapping != null) {
                this.restoreMember(mapping, member);
            }
        }

        this.config.groups().remove(group);
        this.save();
    }

    public void renameGroup(String groupId, String name) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.findGroup(groupId).ifPresent(group -> {
            group.setName(name);
            this.save();
        });
    }

    public void setGroupTrigger(String groupId, SerializedKey triggerKey) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.setGroupTrigger(groupId, triggerKey, KeyModifier.NONE);
    }

    public void setGroupTrigger(String groupId, SerializedKey triggerKey, KeyModifier triggerModifier) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.findGroup(groupId).ifPresent(group -> {
            group.setTriggerKey(triggerKey.asConfigString());
            group.setTriggerModifier(safeModifier(triggerModifier).name());
            this.applyGroupMembers(group);
            this.save();
        });
    }

    public void assignToGroup(KeyMapping mapping, String groupId) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.ensureLoaded();
        if (groupId == null) {
            this.removeFromGroup(mapping);
            return;
        }

        KeybindGroupConfig targetGroup = this.findGroup(groupId).orElse(null);
        if (targetGroup == null) {
            return;
        }

        this.removeFromGroup(mapping);
        targetGroup.members().add(new KeybindMemberConfig(
            mapping.getName(),
            SerializedKey.fromInputKey(currentKey(mapping)).asConfigString(),
            KeyModifier.NONE.name()
        ));
        this.applyGroupMember(mapping, targetGroup, targetGroup.members().get(targetGroup.members().size() - 1));
        this.save();
    }

    public void removeFromGroup(KeyMapping mapping) {
        if (!this.config().groupsEnabled()) {
            return;
        }
        this.ensureLoaded();
        for (KeybindGroupConfig group : this.config.groups()) {
            KeybindMemberConfig member = group.members().stream()
                .filter(candidate -> candidate.keybindId().equals(mapping.getName()))
                .findFirst()
                .orElse(null);
            if (member == null) {
                continue;
            }

            this.restoreMember(mapping, member);
            group.members().remove(member);
            this.save();
            return;
        }
    }

    public void syncRuntimeState() {
        this.ensureLoaded();
        if (this.syncInProgress || Minecraft.getInstance().options == null
            || Minecraft.getInstance().options.keyMappings.length == 0) {
            return;
        }

        this.syncInProgress = true;
        boolean changed = false;
        try {
            for (KeybindGroupConfig group : this.config.groups()) {
                SerializedKey trigger = SerializedKey.parse(group.triggerKey());
                KeyModifier triggerModifier = this.groupTriggerModifier(group);
                for (KeybindMemberConfig member : group.members()) {
                    KeyMapping mapping = this.resolveKeyMapping(member.keybindId()).orElse(null);
                    if (mapping == null) {
                        continue;
                    }

                    SerializedKey currentKey = SerializedKey.fromInputKey(currentKey(mapping));
                    KeyModifier currentModifier = KeyModifier.NONE;
                    if (!this.config.groupsEnabled()) {
                        if (!member.suspended()) {
                            if (Objects.equals(currentKey, trigger)) {
                                this.restoreMember(mapping, member);
                            }
                            member.setSuspended(true);
                            changed = true;
                        }
                        continue;
                    }
                    if (member.suspended()) {
                        // Capture edits made while suspended, even if they equal the group trigger.
                        member.setOriginalKey(currentKey.asConfigString());
                        member.setOriginalModifier(currentModifier.name());
                        member.setSuspended(false);
                        changed = true;
                    }

                    SerializedKey originalKey = SerializedKey.parse(member.originalKey());
                    KeyModifier originalModifier = parseModifier(member.originalModifier());

                    if (!Objects.equals(currentKey, trigger)
                        && !sameBinding(currentKey, currentModifier, originalKey, originalModifier)) {
                        member.setOriginalKey(currentKey.asConfigString());
                        member.setOriginalModifier(currentModifier.name());
                        changed = true;
                    }

                    this.applyGroupMember(mapping, group, member);
                }
            }
            if (changed) {
                this.save();
            }
        } finally {
            this.syncInProgress = false;
        }
    }

    public KeyUsageSummary usageFor(InputConstants.Key key) {
        SerializedKey serializedKey = SerializedKey.fromInputKey(key);
        if (serializedKey.isUnknown()) {
            // "Not bound" is not a real trigger and never conflicts.
            return KeyUsageSummary.empty(serializedKey);
        }
        return summarizeBindings(this.collectBindingStates()).getOrDefault(serializedKey, KeyUsageSummary.empty(serializedKey));
    }

    public List<KeyBindingState> collectBindingStates() {
        this.ensureLoaded();
        List<KeyBindingState> states = new ArrayList<>();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            Optional<KeybindGroupConfig> group = this.groupFor(mapping);
            states.add(new KeyBindingState(
                mapping.getName(),
                mapping,
                SerializedKey.fromInputKey(currentKey(mapping)),
                group.map(this::groupTriggerModifier).orElse(KeyModifier.NONE),
                this.isIgnored(mapping),
                group.map(KeybindGroupConfig::id).orElse(null),
                group.map(KeybindGroupConfig::name).orElse(null)
            ));
        }

        states.sort(Comparator
            .comparing(KeyBindingState::groupName, Comparator.nullsLast(String::compareToIgnoreCase))
            .thenComparing(state -> categoryString(state.mapping()))
            .thenComparing(state -> ComponentStringCache.keyName(state.mapping())));
        return states;
    }

    public List<SerializedKey> customKeysForLayout(Set<SerializedKey> representedKeys) {
        return this.collectBindingStates().stream()
            .map(KeyBindingState::effectiveKey)
            .filter(key -> !representedKeys.contains(key))
            .filter(key -> !key.isUnknown())
            .distinct()
            .sorted(Comparator.comparing(SerializedKey::asConfigString))
            .toList();
    }

    public static Map<SerializedKey, KeyUsageSummary> summarizeBindings(Collection<KeyBindingState> states) {
        List<KeyBindingState> nonUnknownStates = states.stream()
            .filter(state -> !state.effectiveKey().isUnknown())
            .toList();

        List<ConflictBindingState> descriptors = nonUnknownStates.stream()
            .map(state -> new ConflictBindingState(state.keybindId(), state.effectiveKey(), state.ignored(), state.groupId()))
            .toList();
        Map<SerializedKey, ConflictSummary> conflictByKey = summarizeConflictStates(descriptors);

        Map<SerializedKey, KeyUsageSummary> summaryByKey = new LinkedHashMap<>();
        Map<SerializedKey, List<KeyBindingState>> byKey = new LinkedHashMap<>();
        for (KeyBindingState state : nonUnknownStates) {
            byKey.computeIfAbsent(state.effectiveKey(), unused -> new ArrayList<>()).add(state);
        }

        for (Map.Entry<SerializedKey, List<KeyBindingState>> entry : byKey.entrySet()) {
            ConflictSummary conflictSummary = conflictByKey.getOrDefault(entry.getKey(), new ConflictSummary(false, false, 0));
            summaryByKey.put(entry.getKey(), new KeyUsageSummary(
                entry.getKey(),
                List.copyOf(entry.getValue()),
                conflictSummary.conflict(),
                conflictSummary.used(),
                conflictSummary.ignoredCount()
            ));
        }
        return summaryByKey;
    }

    public static Map<SerializedKey, ConflictSummary> summarizeConflictStates(Collection<ConflictBindingState> states) {
        Map<SerializedKey, ConflictSummary> summaryByKey = new LinkedHashMap<>();
        Map<String, KeyConflictAnalyzer.ConflictSummary> analyzed = KeyConflictAnalyzer.summarize(states.stream()
            .map(state -> new KeyConflictAnalyzer.ConflictBindingState(
                state.keybindId(),
                state.effectiveKey().asConfigString(),
                state.ignored(),
                state.groupId()))
            .toList());

        for (Map.Entry<String, KeyConflictAnalyzer.ConflictSummary> entry : analyzed.entrySet()) {
            KeyConflictAnalyzer.ConflictSummary summary = entry.getValue();
            summaryByKey.put(SerializedKey.parse(entry.getKey()), new ConflictSummary(summary.conflict(), summary.used(), summary.ignoredCount()));
        }
        return summaryByKey;
    }

    public static String categoryString(KeyMapping mapping) {
        return KeybindCategories.id(mapping.getCategory());
    }

    public static InputConstants.Key currentKey(KeyMapping mapping) {
        return ((KeyMappingAccessor) mapping).viewboard$getKey();
    }

    public boolean allowsInput(KeyMapping mapping, InputConstants.Key inputKey) {
        if (mapping == null || inputKey == null || !Objects.equals(currentKey(mapping), inputKey)) {
            return true;
        }
        return this.groupFor(mapping)
            .map(this::groupTriggerModifier)
            .map(modifier -> modifier.isActive(inputKey))
            .orElse(true);
    }

    public KeyModifier effectiveModifier(KeyMapping mapping) {
        return this.groupFor(mapping).map(this::groupTriggerModifier).orElse(KeyModifier.NONE);
    }

    public boolean allowsCurrentModifiers(KeyMapping mapping) {
        return this.effectiveModifier(mapping).isActive(currentKey(mapping));
    }

    public void save() {
        if (this.batchDepth > 0) return;
        this.ensureLoaded();
        ViewBoardConfigStore.save(this.config);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options != null) {
            minecraft.options.save();
        }
    }

    private void restoreMember(KeyMapping mapping, KeybindMemberConfig member) {
        mapping.setKey(SerializedKey.parse(member.originalKey()).toInputKey());
        KeyMapping.resetMapping();
    }

    private void applyGroupMembers(KeybindGroupConfig group) {
        for (KeybindMemberConfig member : group.members()) {
            this.resolveKeyMapping(member.keybindId()).ifPresent(mapping -> this.applyGroupMember(mapping, group, member));
        }
    }

    private void applyGroupMember(KeyMapping mapping, KeybindGroupConfig group, KeybindMemberConfig member) {
        mapping.setKey(SerializedKey.parse(group.triggerKey()).toInputKey());
        KeyMapping.resetMapping();
    }

    private KeyModifier groupTriggerModifier(KeybindGroupConfig group) {
        return parseModifier(group.triggerModifier());
    }

    private Optional<KeybindGroupConfig> findGroup(String groupId) {
        return this.config().groups().stream().filter(group -> Objects.equals(group.id(), groupId)).findFirst();
    }

    private Optional<KeyMapping> resolveKeyMapping(String keybindId) {
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (mapping.getName().equals(keybindId)) {
                return Optional.of(mapping);
            }
        }
        return Optional.empty();
    }

    public static KeyModifier parseModifier(String raw) {
        if (raw == null || raw.isBlank()) {
            return KeyModifier.NONE;
        }

        try {
            return KeyModifier.valueOf(raw);
        } catch (IllegalArgumentException exception) {
            return KeyModifier.NONE;
        }
    }

    /** Name the actual modifier without rendering or parsing a complete shortcut. */
    public static Component displayModifierName(KeyModifier modifier) {
        KeyModifier resolved = safeModifier(modifier);
        return switch (resolved.name()) {
            case "NONE" -> Component.empty();
            case "SHIFT" -> Component.translatable("viewboard.modifier.shift");
            case "ALT" -> Component.translatable("viewboard.modifier.alt");
            case "CONTROL", "CONTROL_OR_COMMAND" -> Component.translatable(
                resolved.matches(InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SUPER))
                    ? "viewboard.modifier.command" : "viewboard.modifier.control");
            default -> Component.literal(resolved.name());
        };
    }

    public static Component displayBindingMessage(SerializedKey key, KeyModifier modifier) {
        SerializedKey safeKey = key == null ? SerializedKey.fromInputKey(InputConstants.UNKNOWN) : key;
        KeyModifier safeModifier = safeModifier(modifier);
        return safeModifier.getCombinedName(safeKey.toInputKey(), safeKey::displayName);
    }

    public static String displayBindingLabel(SerializedKey key, KeyModifier modifier) {
        return displayBindingMessage(key, modifier).getString();
    }

    private static boolean sameBinding(SerializedKey leftKey, KeyModifier leftModifier, SerializedKey rightKey, KeyModifier rightModifier) {
        return Objects.equals(leftKey, rightKey) && safeModifier(leftModifier) == safeModifier(rightModifier);
    }

    private static KeyModifier safeModifier(KeyModifier modifier) {
        return modifier == null ? KeyModifier.NONE : modifier;
    }

    public record KeyBindingState(
        String keybindId,
        KeyMapping mapping,
        SerializedKey effectiveKey,
        KeyModifier effectiveModifier,
        boolean ignored,
        String groupId,
        String groupName
    ) {
    }

    public record KeyUsageSummary(
        SerializedKey key,
        List<KeyBindingState> states,
        boolean conflict,
        boolean used,
        int ignoredCount
    ) {
        public static KeyUsageSummary empty(SerializedKey key) {
            return new KeyUsageSummary(key, List.of(), false, false, 0);
        }
    }

    public record ConflictBindingState(
        String keybindId,
        SerializedKey effectiveKey,
        boolean ignored,
        String groupId
    ) {
    }

    public record ConflictSummary(boolean conflict, boolean used, int ignoredCount) {
    }

    private static final class ComponentStringCache {
        private static final Map<String, String> KEY_NAMES = new HashMap<>();

        private ComponentStringCache() {
        }

        private static String keyName(KeyMapping mapping) {
            return KEY_NAMES.computeIfAbsent(mapping.getName(), unused -> mapping.getTranslatedKeyMessage().getString());
        }
    }
}
