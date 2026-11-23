package com.mx.viewboard.client.keybind;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ViewBoardClientConfig {
    private boolean simpleMode;
    private boolean compactTooltips;
    private String ignoreFeature = "default";
    private String keybindGroupsFeature = "default";
    private String controlsListWidthFeature = "default";

    private String selectedLayout = KeyboardLayoutId.QWERTY.name();
    private String controlsListWidthMode = ControlsListWidthMode.DEFAULT.name();
    private final Set<String> ignoredBindings = new LinkedHashSet<>();
    private final List<KeybindGroupConfig> groups = new ArrayList<>();

    public boolean compactTooltips() {
        return this.compactTooltips;
    }

    public boolean ignoreEnabled() {
        return FeatureMode.resolve(this.ignoreFeature, this.simpleMode);
    }

    public boolean groupsEnabled() {
        return FeatureMode.resolve(this.keybindGroupsFeature, this.simpleMode);
    }

    public boolean controlsListWidthEnabled() {
        return FeatureMode.resolve(this.controlsListWidthFeature, this.simpleMode);
    }

    public boolean rulesEnabled() {
        return this.ignoreEnabled() || this.groupsEnabled();
    }

    public KeyboardLayoutId selectedLayout() {
        try {
            return KeyboardLayoutId.valueOf(this.selectedLayout);
        } catch (IllegalArgumentException exception) {
            return KeyboardLayoutId.QWERTY;
        }
    }

    public void setSelectedLayout(KeyboardLayoutId layoutId) {
        this.selectedLayout = layoutId.name();
    }

    public ControlsListWidthMode controlsListWidthMode() {
        try {
            return ControlsListWidthMode.valueOf(this.controlsListWidthMode);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return ControlsListWidthMode.DEFAULT;
        }
    }

    public void setControlsListWidthMode(ControlsListWidthMode mode) {
        this.controlsListWidthMode = mode.name();
    }

    public Set<String> ignoredBindings() {
        return this.ignoredBindings;
    }

    public List<KeybindGroupConfig> groups() {
        return this.groups;
    }
}
