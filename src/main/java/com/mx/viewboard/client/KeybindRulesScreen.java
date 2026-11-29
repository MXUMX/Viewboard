package com.mx.viewboard.client;

import com.mx.viewboard.client.keybind.KeybindGroupConfig;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.FormattedCharSequence;
import com.mx.viewboard.client.layout.ManagementScreenLayout;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class KeybindRulesScreen extends Screen implements LiveConfigScreen {
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_SUBTEXT = 0xFFB8B8B8;
    private static final int COLOR_PANEL = 0xE0151515;
    private static final int COLOR_BORDER = 0xFF2B2B2B;
    private static final int ROW_HEIGHT = 28;
    private static final int FOOTER_H = 34;
    private static final int PADDING = 12;

    private ManagementScreenLayout.Plan frame;
    private List<FormattedCharSequence> subtitleLines = List.of();
    private final Screen parent;
    private final String targetGroupId;
    private final ViewBoardKeybindRules rules = ViewBoardKeybindRules.getInstance();
    private EditBox searchBox;
    private Button filterButton;
    private RulesList rulesList;
    private String lastSearch = "";
    private IgnoredFilter ignoredFilter = IgnoredFilter.ALL;
    private Button backButton;

    public KeybindRulesScreen(Screen parent) {
        super(Component.translatable("viewboard.rules.title"));
        this.parent = parent;
        this.targetGroupId = null;
    }

    public KeybindRulesScreen(Screen parent, String targetGroupId) {
        super(Component.translatable("viewboard.rules.title"));
        this.parent = parent;
        this.targetGroupId = targetGroupId;
    }

    @Override
    protected void init() {
        this.rules.ensureLoaded();
        Component subtitle = this.targetGroupId == null
            ? Component.translatable(this.rules.config().ignoreEnabled()
                ? (this.rules.config().groupsEnabled() ? "viewboard.rules.subtitle" : "viewboard.rules.subtitle_ignore")
                : "viewboard.rules.subtitle_groups")
            : Component.translatable("viewboard.rules.assign_subtitle", this.targetGroupName());
        this.subtitleLines = this.font.split(subtitle, Math.max(1, this.width - 32));
        this.frame = ManagementScreenLayout.fit(this.height, this.font.lineHeight, this.subtitleLines.size(), 1);

        this.searchBox = new EditBox(this.font, PADDING + 8, this.frame.toolbarTop(), this.searchBoxWidth(), 20, Component.translatable("viewboard.rules.search"));
        this.searchBox.setHint(Component.translatable("viewboard.rules.search"));
        this.searchBox.setMaxLength(80);
        this.addRenderableWidget(this.searchBox);

        this.filterButton = this.addRenderableWidget(Button.builder(Component.empty(), button -> {
            this.ignoredFilter = this.ignoredFilter.next();
            this.refreshFilterButton();
            this.refreshList();
        }).bounds(this.searchBox.getX() + this.searchBox.getWidth() + 6, this.frame.toolbarTop(), 96, 20).build());
        this.refreshFilterButton();

        int listTop = this.frame.listTop();
        int listBottom = this.frame.footerTop();
        this.rulesList = this.addRenderableWidget(new RulesList(Minecraft.getInstance(), this.width, this.height, listTop, ROW_HEIGHT));
        this.rulesList.updateSize(this.width, this.height, listTop, listBottom);
        this.refreshList();

        this.backButton = this.addRenderableWidget(Button.builder(this.targetGroupId == null ? Component.translatable("gui.back") : Component.translatable("viewboard.rules.close"), button -> this.onClose())
            .bounds(this.width / 2 - 75, this.height - 28, 150, 20)
            .build());
    }

    @Override
    public Screen configParent() { return this.parent; }

    @Override
    public boolean configAvailable() {
        return this.rules.config().rulesEnabled() && (this.targetGroupId == null
            || this.rules.groups().stream().anyMatch(group -> group.id().equals(this.targetGroupId)));
    }

    @Override
    public void refreshConfig() {
        String query = this.searchBox.getValue();
        this.rebuildWidgets();
        this.searchBox.setValue(query);
        this.refreshList();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        if (this.searchBox != null) {
            this.searchBox.setX(PADDING + 8);
            this.searchBox.setWidth(this.searchBoxWidth());
        }
        if (this.filterButton != null && this.searchBox != null) {
            this.filterButton.setPosition(this.searchBox.getX() + this.searchBox.getWidth() + 6, this.searchBox.getY());
        }
        if (this.backButton != null) {
            this.backButton.setPosition(this.width / 2 - 75, this.height - 28);
        }
        if (this.rulesList != null && this.searchBox != null) {
            int listTop = this.frame.listTop();
            int listBottom = this.frame.footerTop();
            this.rulesList.updateSize(this.width, this.height, listTop, listBottom);
        }
    }

    @Override
    public void tick() {
        super.tick();
        String currentSearch = this.searchBox.getValue();
        if (!currentSearch.equals(this.lastSearch)) {
            this.refreshList();
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics) {
        super.renderBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        int left = 0;
        int right = this.width;
        int top = this.frame.listTop();
        int bottom = this.frame.footerTop();

        // Keep Minecraft's background in the header and footer.
        guiGraphics.fill(left, top, right, bottom, COLOR_PANEL);
        guiGraphics.fill(left, top, right, top + 1, COLOR_BORDER);
        guiGraphics.fill(left, bottom - 1, right, bottom, COLOR_BORDER);
        guiGraphics.fill(left, top, left + 1, bottom, COLOR_BORDER);
        guiGraphics.fill(right - 1, top, right, bottom, COLOR_BORDER);
        this.renderToolbarFrame(guiGraphics, this.searchBox.getY() - 4, this.searchBox.getY() + this.searchBox.getHeight() + 4);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.frame.titleY(), COLOR_TEXT);
        int subtitleY = this.frame.subtitleY();
        for (var line : this.subtitleLines) {
            guiGraphics.drawCenteredString(this.font, line, this.width / 2, subtitleY, COLOR_SUBTEXT);
            subtitleY += this.font.lineHeight + 1;
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderToolbarWidgetBorder(guiGraphics, this.searchBox);
        this.renderToolbarWidgetBorder(guiGraphics, this.filterButton);
    }

    private void renderToolbarFrame(GuiGraphics guiGraphics, int top, int bottom) {
        int left = PADDING + 4;
        int right = this.width - PADDING - 4;
        guiGraphics.fill(left, top, right, bottom, 0xAA050505);
        guiGraphics.fill(left, top, right, top + 1, COLOR_BORDER);
        guiGraphics.fill(left, bottom - 1, right, bottom, COLOR_BORDER);
        guiGraphics.fill(left, top, left + 1, bottom, COLOR_BORDER);
        guiGraphics.fill(right - 1, top, right, bottom, COLOR_BORDER);
    }

    private void renderToolbarWidgetBox(GuiGraphics guiGraphics, AbstractWidget widget) {
        if (widget == null) {
            return;
        }
        int left = widget.getX() - 1;
        int top = widget.getY() - 1;
        int right = widget.getX() + widget.getWidth() + 1;
        int bottom = widget.getY() + widget.getHeight() + 1;
        guiGraphics.fill(left, top, right, bottom, 0xFF111820);
        guiGraphics.fill(left, top, right, top + 1, COLOR_BORDER);
        guiGraphics.fill(left, bottom - 1, right, bottom, COLOR_BORDER);
        guiGraphics.fill(left, top, left + 1, bottom, COLOR_BORDER);
        guiGraphics.fill(right - 1, top, right, bottom, COLOR_BORDER);
    }

    private void renderToolbarWidgetBorder(GuiGraphics guiGraphics, AbstractWidget widget) {
        if (widget == null) {
            return;
        }
        int left = widget.getX() - 1;
        int top = widget.getY() - 1;
        int right = widget.getX() + widget.getWidth() + 1;
        int bottom = widget.getY() + widget.getHeight() + 1;
        int border = widget.isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF8A94A3;
        guiGraphics.fill(left, top, right, top + 1, border);
        guiGraphics.fill(left, bottom - 1, right, bottom, border);
        guiGraphics.fill(left, top, left + 1, bottom, border);
        guiGraphics.fill(right - 1, top, right, bottom, border);
    }

    private void refreshList() {
        this.lastSearch = this.searchBox == null ? "" : this.searchBox.getValue();
        String query = this.lastSearch.trim().toLowerCase(Locale.ROOT);
        List<KeyMapping> mappings = new ArrayList<>(List.of(Minecraft.getInstance().options.keyMappings));
        mappings.sort(Comparator
            .comparing((KeyMapping mapping) -> ViewBoardKeybindRules.categoryString(mapping), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(KeyMapping::getName, String.CASE_INSENSITIVE_ORDER));

        List<RuleEntry> entries = new ArrayList<>();
        for (KeyMapping mapping : mappings) {
            boolean ignored = this.rules.isIgnored(mapping);
            if (this.ignoredFilter == IgnoredFilter.IGNORED_ONLY && !ignored) {
                continue;
            }
            if (this.ignoredFilter == IgnoredFilter.ACTIVE_ONLY && ignored) {
                continue;
            }

            String haystack = (ViewBoardKeybindRules.categoryString(mapping) + " " + Component.translatable(mapping.getName()).getString()).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }

            entries.add(new RuleEntry(mapping));
        }
        this.rulesList.replace(entries);
    }

    private int searchBoxWidth() {
        return Math.max(120, Math.min(240, this.width - (PADDING + 8) * 2 - 102));
    }

    private void refreshFilterButton() {
        if (this.filterButton != null) {
            this.filterButton.setMessage(Component.translatable(this.ignoredFilter.translationKey));
            this.filterButton.visible = this.targetGroupId == null && this.rules.config().ignoreEnabled();
            this.filterButton.active = this.filterButton.visible;
        }
    }

    private KeybindGroupConfig targetGroup() {
        if (this.targetGroupId == null) {
            return null;
        }
        return this.rules.groups().stream().filter(group -> group.id().equals(this.targetGroupId)).findFirst().orElse(null);
    }

    private Component targetGroupName() {
        KeybindGroupConfig group = this.targetGroup();
        return group == null ? Component.literal("-") : Component.literal(group.name());
    }

    private final class RulesList extends ContainerObjectSelectionList<RuleEntry> {
        private RulesList(Minecraft minecraft, int width, int height, int top, int itemHeight) {
            super(minecraft, width, height, top, height - FOOTER_H - 6, itemHeight);
        }

        @Override
        public int getRowWidth() {
            return Math.max(40, this.width - PADDING * 2 - 18);
        }

        @Override
        public int getRowLeft() {
            return PADDING + 2;
        }
        protected int getScrollbarPosition() {
            return this.width - PADDING - 6;
        }

        private void replace(List<RuleEntry> entries) {
            this.replaceEntries(entries);
        }
    }

    private final class RuleEntry extends ContainerObjectSelectionList.Entry<RuleEntry> {
        private final KeyMapping mapping;
        private final Button ignoreButton;
        private final Button groupButton;
        private int ignoreWidth = 88;
        private int groupWidth = 110;

        private RuleEntry(KeyMapping mapping) {
            this.mapping = mapping;
            this.ignoreButton = Button.builder(Component.empty(), button -> {
                rules.setIgnored(this.mapping, !rules.isIgnored(this.mapping));
                KeybindRulesScreen.this.refreshList();
            }).bounds(0, 0, this.ignoreWidth, 20).build();
            this.groupButton = Button.builder(Component.empty(), button -> this.handleGroupButtonClick())
                .bounds(0, 0, this.groupWidth, 20)
                .build();
            this.refreshButtons();
            this.ignoreButton.visible = rules.config().ignoreEnabled() && KeybindRulesScreen.this.targetGroupId == null;
            this.ignoreButton.active = this.ignoreButton.visible;
            this.groupButton.visible = rules.config().groupsEnabled();
            this.groupButton.active &= this.groupButton.visible;
        }

        @Override
        public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {
            int rowTop = top + 2;
            int rowHeight = ROW_HEIGHT - 4;

            int available = width - 8 - 6;
            int desired = KeybindRulesScreen.this.targetGroupId == null ? 88 + 110 : 132;
            if (available < desired) {
                int shrink = desired - available;
                int ignore = Math.max(60, 88 - shrink / 2);
                int group = Math.max(80, (KeybindRulesScreen.this.targetGroupId == null ? 110 : 132) - (shrink - (88 - ignore)));
                this.ignoreWidth = ignore;
                this.groupWidth = group;
                this.ignoreButton.setWidth(ignore);
                this.groupButton.setWidth(group);
            } else {
                if (this.ignoreWidth != 88) {
                    this.ignoreWidth = 88;
                    this.ignoreButton.setWidth(88);
                }
                int targetGroupWidth = KeybindRulesScreen.this.targetGroupId == null ? 110 : 132;
                if (this.groupWidth != targetGroupWidth) {
                    this.groupWidth = targetGroupWidth;
                    this.groupButton.setWidth(targetGroupWidth);
                }
            }

            int ignoreX = left + width - this.ignoreButton.getWidth() - 4;
            int groupX = this.ignoreButton.visible ? ignoreX - this.groupButton.getWidth() - 6 : left + width - this.groupButton.getWidth() - 4;

            guiGraphics.fill(left, rowTop, left + width, rowTop + rowHeight, hovered ? 0x552E2E2E : 0x33242424);
            guiGraphics.fill(left, rowTop, left + width, rowTop + 1, COLOR_BORDER);
            guiGraphics.fill(left, rowTop + rowHeight - 1, left + width, rowTop + rowHeight, COLOR_BORDER);

            this.groupButton.setPosition(groupX, rowTop + 2);
            this.ignoreButton.setPosition(ignoreX, rowTop + 2);
            this.groupButton.render(guiGraphics, mouseX, mouseY, partialTick);
            if (KeybindRulesScreen.this.targetGroupId == null) {
                this.ignoreButton.render(guiGraphics, mouseX, mouseY, partialTick);
            }

            int textRight = (this.groupButton.visible ? groupX : ignoreX) - 8;
            String title = Component.translatable(this.mapping.getName()).getString();
            String category = ViewBoardKeybindRules.categoryLabel(ViewBoardKeybindRules.categoryString(this.mapping)).getString();
            String key = this.mapping.getTranslatedKeyMessage().getString();

            guiGraphics.drawString(font, font.plainSubstrByWidth(title, Math.max(0, textRight - left - 12)), left + 8, rowTop + 4, COLOR_TEXT, false);
            guiGraphics.drawString(font, font.plainSubstrByWidth(category + " | " + key, Math.max(0, textRight - left - 12)), left + 8, rowTop + 14, COLOR_SUBTEXT, false);

        }

        @Override
        public List<? extends GuiEventListener> children() {
            return java.util.stream.Stream.of(this.ignoreButton, this.groupButton).filter(button -> button.visible).toList();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return java.util.stream.Stream.of(this.ignoreButton, this.groupButton).filter(button -> button.visible).toList();
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.groupButton.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            return KeybindRulesScreen.this.targetGroupId == null && this.ignoreButton.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            return this.groupButton.mouseReleased(mouseX, mouseY, button)
                || (KeybindRulesScreen.this.targetGroupId == null && this.ignoreButton.mouseReleased(mouseX, mouseY, button));
        }

        private void refreshButtons() {
            this.ignoreButton.setMessage(Component.translatable(
                rules.isIgnored(this.mapping) ? "viewboard.rules.ignore_on" : "viewboard.rules.ignore_off"));

            KeybindGroupConfig group = rules.groupFor(this.mapping).orElse(null);
            if (KeybindRulesScreen.this.targetGroupId == null) {
                this.groupButton.active = true;
                this.groupButton.setMessage(Component.translatable(
                    group == null ? "viewboard.rules.group_none" : "viewboard.rules.group_named",
                    group == null ? Component.empty() : Component.literal(group.name())));
            } else if (group == null) {
                this.groupButton.active = KeybindRulesScreen.this.targetGroup() != null;
                this.groupButton.setMessage(Component.translatable("viewboard.rules.add_to_group"));
            } else if (group.id().equals(KeybindRulesScreen.this.targetGroupId)) {
                this.groupButton.active = true;
                this.groupButton.setMessage(Component.translatable("viewboard.rules.remove_from_group"));
            } else {
                this.groupButton.active = false;
                this.groupButton.setMessage(Component.translatable("viewboard.rules.in_other_group", Component.literal(group.name())));
            }
        }

        private void handleGroupButtonClick() {
            if (KeybindRulesScreen.this.targetGroupId == null) {
                Minecraft.getInstance().setScreen(new GroupEditorScreen(KeybindRulesScreen.this, this.mapping));
                return;
            }

            KeybindGroupConfig group = rules.groupFor(this.mapping).orElse(null);
            if (group == null) {
                rules.assignToGroup(this.mapping, KeybindRulesScreen.this.targetGroupId);
            } else if (group.id().equals(KeybindRulesScreen.this.targetGroupId)) {
                rules.removeFromGroup(this.mapping);
            }
            KeybindRulesScreen.this.refreshList();
        }
    }

    private enum IgnoredFilter {
        ALL("viewboard.rules.filter_all"),
        IGNORED_ONLY("viewboard.rules.filter_ignored"),
        ACTIVE_ONLY("viewboard.rules.filter_active");

        private final String translationKey;

        IgnoredFilter(String translationKey) {
            this.translationKey = translationKey;
        }

        private IgnoredFilter next() {
            return switch (this) {
                case ALL -> IGNORED_ONLY;
                case IGNORED_ONLY -> ACTIVE_ONLY;
                case ACTIVE_ONLY -> ALL;
            };
        }
    }
}
