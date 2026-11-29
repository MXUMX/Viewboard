package com.mx.viewboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mx.viewboard.client.keybind.SerializedKey;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import com.mx.viewboard.client.layout.KeyboardLayout;
import com.mx.viewboard.client.layout.KeyboardGeometry;
import com.mx.viewboard.client.layout.KeyboardViewModel;
import com.mx.viewboard.client.layout.VisualKey;
import com.mx.viewboard.client.layout.VisualSection;
import java.util.List;
import java.util.ArrayList;
import com.mx.viewboard.client.layout.KeyboardToolbarLayout;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class KeyboardViewScreen extends Screen implements LiveConfigScreen {
    private static final int COLOR_UNUSED = 0xFFEFEFEF;
    private static final int COLOR_SINGLE = 0xFF59D978;
    private static final int COLOR_CONFLICT = 0xFFE05252;
    private static final int COLOR_BORDER = 0xFF2B2B2B;
    private static final int COLOR_PANEL = 0xF0181818;
    private static final int COLOR_SECTION = 0x662C2C2C;
    private static final int COLOR_TEXT_DARK = 0xFF000000;
    private static final int COLOR_TEXT_LIGHT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_SUBTLE = 0xFFB8B8B8;

    private final Screen parent;
    private final ViewBoardKeybindRules rules = ViewBoardKeybindRules.getInstance();
    private KeyboardViewModel viewModel;
    private KeyBounds hoveredKey;
    private Button layoutButton;
    private final List<Button> toolbarButtons = new ArrayList<>();
    private List<FormattedCharSequence> subtitleLines = List.of();
    private int panelTop, legendTop, keyboardTop, keyboardBottom, keyboardScroll, keyboardMaxScroll;

    public KeyboardViewScreen(Screen parent) {
        super(Component.translatable("viewboard.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.rules.ensureLoaded();
        this.rules.syncRuntimeState();
        this.rebuildViewModel();

        this.toolbarButtons.clear();
        this.keyboardScroll = 0;
        this.subtitleLines = this.height < 260 ? List.of() : this.font.split(
            Component.translatable("viewboard.screen.subtitle"), Math.max(1, this.width - 32));
        this.layoutButton = this.addToolbarButton(Button.builder(Component.empty(), button -> {
            this.rules.cycleLayout();
            this.rebuildViewModel();
            this.refreshButtons();
        }).bounds(0, 0, 120, 20).build());

        if (this.rules.config().rulesEnabled()) {
            this.addToolbarButton(Button.builder(Component.translatable("viewboard.screen.manage"), button ->
                    Minecraft.getInstance().setScreen(new KeybindRulesScreen(this)))
                .bounds(0, 0, 120, 20)
                .build());
        }

        if (this.rules.config().groupsEnabled()) {
            this.addToolbarButton(Button.builder(Component.translatable("viewboard.screen.groups"), button ->
                    Minecraft.getInstance().setScreen(new GroupEditorScreen(this)))
                .bounds(0, 0, 120, 20)
                .build());
        }

        this.addToolbarButton(Button.builder(Component.translatable("gui.back"), button -> this.onClose())
            .bounds(0, 0, 120, 20)
            .build());

        this.refreshButtons();
    }

    @Override
    public Screen configParent() { return this.parent; }

    @Override
    public void refreshConfig() {
        int scroll = this.keyboardScroll;
        this.rebuildWidgets();
        this.keyboardScroll = scroll;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderMenuBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.hoveredKey = null;
        this.rules.syncRuntimeState();
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        this.renderPanel(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 8, COLOR_TEXT_LIGHT);
        int subtitleY = 18;
        for (var line : this.subtitleLines) {
            guiGraphics.drawCenteredString(this.font, line, this.width / 2, subtitleY, COLOR_TEXT_SUBTLE);
            subtitleY += this.font.lineHeight + 1;
        }
        int legendBottom = this.renderLegend(guiGraphics, this.legendTop);
        int contentTop = legendBottom + 8;
        boolean scrollable = KeyboardGeometry.fitScrollable(this.viewModel.bounds(), this.width,
            contentTop, this.height - 20, this.keyboardScroll).maxScroll() > 0;
        this.renderKeyboard(guiGraphics, mouseX, mouseY, contentTop, this.height - (scrollable ? 36 : 20));
        if (scrollable) guiGraphics.drawCenteredString(this.font, Component.translatable("viewboard.keyboard.scroll"),
            this.width / 2, this.height - 26, COLOR_TEXT_SUBTLE);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (this.hoveredKey != null) {
            var hovered = this.hoveredKey;
            com.mx.viewboard.client.tooltip.ViewBoardPopup.offer(this, hovered.key().id(),
                KeybindTooltips.forKey(hovered.key().key(), this.rules.collectBindingStates()),
                new com.mx.viewboard.client.tooltip.PopupViewport.Rect(hovered.x(), Math.max(hovered.y(), this.keyboardTop),
                    hovered.width(), Math.min(hovered.y() + hovered.height(), this.keyboardBottom) - Math.max(hovered.y(), this.keyboardTop)));
        }
    }

    private void rebuildViewModel() {
        KeyboardViewModel baseModel = KeyboardLayout.build(this.rules.selectedLayout(), List.of());
        List<SerializedKey> customKeys = this.rules.customKeysForLayout(baseModel.representedKeys());
        this.viewModel = KeyboardLayout.build(this.rules.selectedLayout(), customKeys);
        this.keyboardScroll = 0;
    }

    private Button addToolbarButton(Button button) {
        this.toolbarButtons.add(this.addRenderableWidget(button));
        return button;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double delta) {
        if (this.keyboardMaxScroll > 0 && mouseX >= 18 && mouseX < this.width - 18
            && mouseY >= this.keyboardTop && mouseY < this.keyboardBottom && delta != 0) {
            this.keyboardScroll = Math.max(0, Math.min(this.keyboardMaxScroll,
                this.keyboardScroll - (int) Math.round(delta * 24)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, delta);
    }

    private void refreshButtons() {
        this.layoutButton.setMessage(Component.translatable("viewboard.screen.layout", Component.literal(this.rules.selectedLayout().displayName())));
        int top = this.subtitleLines.isEmpty() ? 30 : 26 + this.subtitleLines.size() * (this.font.lineHeight + 1);
        int preferred = Math.max(120, this.toolbarButtons.stream().mapToInt(button -> this.font.width(button.getMessage()) + 16).max().orElse(120));
        var boxes = KeyboardToolbarLayout.fit(this.width, top, preferred, this.toolbarButtons.size());
        for (int i = 0; i < boxes.size(); i++) {
            var box = boxes.get(i);
            var button = this.toolbarButtons.get(i);
            button.setX(box.x());
            button.setY(box.y());
            button.setWidth(box.width());
        }
        this.panelTop = top - 6;
        this.legendTop = boxes.stream().mapToInt(box -> box.y() + box.height()).max().orElse(top) + 8;
    }

    private void renderPanel(GuiGraphics guiGraphics) {
        int left = 12;
        int top = this.panelTop;
        int right = this.width - 12;
        int bottom = this.height - 12;
        guiGraphics.fill(left, top, right, bottom, COLOR_PANEL);
        guiGraphics.fill(left, top, right, top + 1, COLOR_BORDER);
        guiGraphics.fill(left, bottom - 1, right, bottom, COLOR_BORDER);
        guiGraphics.fill(left, top, left + 1, bottom, COLOR_BORDER);
        guiGraphics.fill(right - 1, top, right, bottom, COLOR_BORDER);
    }

    private int renderLegend(GuiGraphics guiGraphics, int startY) {
        LegendItem[] items = new LegendItem[] {
            new LegendItem(COLOR_SINGLE, Component.translatable(this.height < 260 ? "viewboard.legend.single_short" : "viewboard.legend.single")),
            new LegendItem(COLOR_CONFLICT, Component.translatable(this.height < 260 ? "viewboard.legend.conflict_short" : "viewboard.legend.conflict")),
            new LegendItem(COLOR_UNUSED, Component.translatable(this.height < 260 ? "viewboard.legend.unused_short" : "viewboard.legend.unused"))
        };

        int x = 24;
        int y = startY;
        int maxX = this.width - 24;
        for (LegendItem item : items) {
            int itemWidth = 20 + this.font.width(item.text()) + 12;
            if (x > 24 && x + itemWidth > maxX) {
                x = 24;
                y += 16;
            }

            this.drawLegendChip(guiGraphics, x, y, item.color(), item.text());
            x += itemWidth;
        }

        return y + 14;
    }

    private void drawLegendChip(GuiGraphics guiGraphics, int x, int y, int color, Component text) {
        guiGraphics.fill(x, y, x + 12, y + 12, color);
        guiGraphics.fill(x, y, x + 12, y + 1, COLOR_BORDER);
        guiGraphics.fill(x, y + 11, x + 12, y + 12, COLOR_BORDER);
        guiGraphics.fill(x, y, x + 1, y + 12, COLOR_BORDER);
        guiGraphics.fill(x + 11, y, x + 12, y + 12, COLOR_BORDER);
        guiGraphics.drawString(this.font, text, x + 18, y + 2, COLOR_TEXT_LIGHT, false);
    }

    private void renderKeyboard(GuiGraphics guiGraphics, int mouseX, int mouseY, int contentTop, int contentBottom) {
        this.keyboardTop = contentTop;
        this.keyboardBottom = contentBottom;
        var placement = KeyboardGeometry.fitScrollable(this.viewModel.bounds(), this.width, contentTop, contentBottom, this.keyboardScroll);
        this.keyboardScroll = placement.offset();
        this.keyboardMaxScroll = placement.maxScroll();
        int unitSize = placement.unitSize();
        if (unitSize == 0 || contentBottom <= contentTop) return;
        int startX = placement.originX();
        int startY = placement.originY();

        guiGraphics.enableScissor(18, contentTop, this.width - 18, contentBottom);
        try {
            for (VisualSection section : this.viewModel.sections()) {
                int x = startX + Math.round(section.xUnits() * unitSize);
                int y = startY + Math.round(section.yUnits() * unitSize);
                int width = Math.round(section.widthUnits() * unitSize);
                int height = Math.round(section.heightUnits() * unitSize);

                guiGraphics.fill(x, y, x + width, y + height, COLOR_SECTION);
                guiGraphics.fill(x, y, x + width, y + 1, COLOR_BORDER);
                guiGraphics.fill(x, y + height - 1, x + width, y + height, COLOR_BORDER);
                guiGraphics.fill(x, y, x + 1, y + height, COLOR_BORDER);
                guiGraphics.fill(x + width - 1, y, x + width, y + height, COLOR_BORDER);
            }

            for (VisualKey key : this.viewModel.keys()) {
                int x = startX + Math.round(key.xUnits() * unitSize);
                int y = startY + Math.round(key.yUnits() * unitSize);
                int keyWidth = Math.max(1, Math.round(key.widthUnits() * unitSize));
                int keyHeight = Math.max(1, Math.round(key.heightUnits() * unitSize));
                int color = this.getKeyColor(key.key().toInputKey());
                int textColor = color == COLOR_UNUSED ? COLOR_TEXT_DARK : COLOR_TEXT_LIGHT;

                guiGraphics.fill(x, y, x + keyWidth, y + keyHeight, color);
                guiGraphics.fill(x, y, x + keyWidth, y + 1, COLOR_BORDER);
                guiGraphics.fill(x, y + keyHeight - 1, x + keyWidth, y + keyHeight, COLOR_BORDER);
                guiGraphics.fill(x, y, x + 1, y + keyHeight, COLOR_BORDER);
                guiGraphics.fill(x + keyWidth - 1, y, x + keyWidth, y + keyHeight, COLOR_BORDER);

                this.drawFittedLabel(guiGraphics, this.font, keyLabel(key).getString(), x, y, keyWidth, keyHeight, textColor);

                if (mouseY >= contentTop && mouseY < contentBottom && mouseX >= x && mouseX < x + keyWidth && mouseY >= y && mouseY < y + keyHeight) {
                    this.hoveredKey = new KeyBounds(key, x, y, keyWidth, keyHeight);
                }
            }
        } finally {
            guiGraphics.disableScissor();
        }
        if (placement.maxScroll() > 0) {
            int track = contentBottom - contentTop;
            int thumb = Math.min(track, Math.max(8, track * track / (track + placement.maxScroll())));
            int y = contentTop + (track - thumb) * placement.offset() / placement.maxScroll();
            guiGraphics.fill(this.width - 21, contentTop, this.width - 19, contentBottom, COLOR_BORDER);
            guiGraphics.fill(this.width - 21, y, this.width - 19, y + thumb, COLOR_TEXT_SUBTLE);
        }

    }

    private void drawFittedLabel(GuiGraphics guiGraphics, Font font, String label, int x, int y, int width, int height, int color) {
        if (width <= 4 || height <= 4) {
            return;
        }
        String renderLabel = label;
        float scale = Math.min(1.0F, Math.min((width - 4.0F) / Math.max(1, font.width(label)),
            (height - 4.0F) / Math.max(1, font.lineHeight)));

        int finalWidth = font.width(renderLabel);
        float drawX = x + (width - finalWidth * scale) / 2.0F;
        float drawY = y + (height - font.lineHeight * scale) / 2.0F;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(drawX, drawY, 0.0F);
        guiGraphics.pose().scale(scale, scale, 1.0F);
        guiGraphics.drawString(font, renderLabel, 0, 0, color, false);
        guiGraphics.pose().popPose();
    }

    private int getKeyColor(InputConstants.Key key) {
        ViewBoardKeybindRules.KeyUsageSummary summary = this.rules.usageFor(key);
        if (summary.states().isEmpty()) {
            return COLOR_UNUSED;
        }
        return summary.conflict() ? COLOR_CONFLICT : COLOR_SINGLE;
    }

    private static Component keyLabel(VisualKey key) {
        if (!key.custom() && key.key().type() == InputConstants.Type.MOUSE) {
            return Component.translatable("viewboard.mouse." + key.key().value());
        }
        return Component.literal(key.label());
    }

    private record LegendItem(int color, Component text) {
    }

    private record KeyBounds(VisualKey key, int x, int y, int width, int height) {
    }
}
