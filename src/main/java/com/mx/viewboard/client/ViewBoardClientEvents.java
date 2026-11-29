package com.mx.viewboard.client;

import com.mx.viewboard.ViewBoardMod;
import com.mx.viewboard.client.keybind.ControlsListWidthMode;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ViewBoardMod.MOD_ID, value = Dist.CLIENT)
public final class ViewBoardClientEvents {

    private static final Map<KeyBindsScreen, Button> KEYBOARD_VIEW_BUTTONS = new WeakHashMap<>();
    private static final Map<KeyBindsScreen, Button> WIDTH_BUTTONS = new WeakHashMap<>();
    private static final Map<KeyBindsScreen, List<RowAction>> CONTROLS_ROW_ACTIONS = new WeakHashMap<>();
    private static final ViewBoardKeybindRules RULES = ViewBoardKeybindRules.getInstance();

    private ViewBoardClientEvents() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof KeyBindsScreen keyBindsScreen)) {
            return;
        }

        ensureControlsButtons(keyBindsScreen, event::addListener);
    }

    public static void ensureControlsButtons(KeyBindsScreen keyBindsScreen, Consumer<Button> buttonSink) {
        Minecraft minecraft = Minecraft.getInstance();
        Button button = KEYBOARD_VIEW_BUTTONS.computeIfAbsent(keyBindsScreen, screen -> Button.builder(
                Component.translatable("viewboard.button.open"),
                clicked -> minecraft.setScreen(new KeyboardViewScreen(screen))
            ).bounds(keyBindsScreen.width - 106, keyBindsScreen.height - 27, 100, 20).build());
        if (!keyBindsScreen.children().contains(button)) {
            buttonSink.accept(button);
        }
        KEYBOARD_VIEW_BUTTONS.put(keyBindsScreen, button);

        if (RULES.config().controlsListWidthEnabled()) {
            Button widthButton = WIDTH_BUTTONS.computeIfAbsent(keyBindsScreen, screen -> Button.builder(widthButtonMessage(), clicked -> {
                RULES.cycleControlsListWidthMode();
                clicked.setMessage(widthButtonMessage());
                refreshControlsListLayout(screen);
            }).bounds(keyBindsScreen.width - 126, 6, 120, 20).build());
            if (!keyBindsScreen.children().contains(widthButton)) {
                buttonSink.accept(widthButton);
            }
            WIDTH_BUTTONS.put(keyBindsScreen, widthButton);
        }

        CONTROLS_ROW_ACTIONS.put(keyBindsScreen, new ArrayList<>());
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof KeyBindsScreen keyBindsScreen)) {
            return;
        }

        beforeControlsRender(keyBindsScreen);
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof KeyBindsScreen keyBindsScreen)) {
            return;
        }

        afterControlsRender(keyBindsScreen, event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick());
    }

    public static void beforeControlsRender(KeyBindsScreen keyBindsScreen) {
        ensureControlsButtons(keyBindsScreen, ignored -> {});
        Button button = KEYBOARD_VIEW_BUTTONS.get(keyBindsScreen);
        if (button != null) {
            button.setPosition(keyBindsScreen.width - 106, keyBindsScreen.height - 27);
        }
        Button widthButton = WIDTH_BUTTONS.get(keyBindsScreen);
        if (widthButton != null) {
            widthButton.setPosition(keyBindsScreen.width - 126, 6);
            widthButton.setMessage(widthButtonMessage());
        }

        ControlsScreenBridge.decorate(keyBindsScreen);
    }

    public static void afterControlsRender(KeyBindsScreen keyBindsScreen, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderControlsButtons(keyBindsScreen, guiGraphics, mouseX, mouseY, partialTick);
        ControlsScreenBridge.decorate(keyBindsScreen);
        renderCategoryActions(keyBindsScreen, guiGraphics, mouseX, mouseY);
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof KeyBindsScreen keyBindsScreen)) {
            return;
        }

        if (dispatchRowActionClick(keyBindsScreen, event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();

        if (event.phase == TickEvent.Phase.END && (mc.level != null || mc.screen != null)) {
            ConfigReloadHandler.tick();
            com.mx.viewboard.client.keybind.ViewBoardKeybindRules
                .getInstance()
                .syncRuntimeState();
        }
    }

    public static boolean dispatchRowActionClick(KeyBindsScreen screen, double mouseX, double mouseY) {
        if (dispatchControlsButtonClick(screen, mouseX, mouseY)) {
            return true;
        }

        ClipBounds clip = controlsListClipBounds(screen);
        if (clip != null && clip.contains(mouseX, mouseY)) {
            for (RowAction action : positionControlsRowActions(screen)) {
                if (action.categoryId() != null && action.contains(mouseX, mouseY)) {
                    performRowAction(screen, action);
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean dispatchControlsButtonClick(KeyBindsScreen screen, double mouseX, double mouseY) {
        ensureControlsButtons(screen, ignored -> {});
        Button keyboardViewButton = KEYBOARD_VIEW_BUTTONS.get(screen);
        if (keyboardViewButton != null && keyboardViewButton.mouseClicked(mouseX, mouseY, 0)) {
            return true;
        }
        Button widthButton = WIDTH_BUTTONS.get(screen);
        return widthButton != null && widthButton.mouseClicked(mouseX, mouseY, 0);
    }

    public static void renderControlsButtons(KeyBindsScreen screen, GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ensureControlsButtons(screen, ignored -> {});
        Button keyboardViewButton = KEYBOARD_VIEW_BUTTONS.get(screen);
        if (keyboardViewButton != null) {
            keyboardViewButton.render(graphics, mouseX, mouseY, partialTick);
        }
        Button widthButton = WIDTH_BUTTONS.get(screen);
        if (widthButton != null) {
            widthButton.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private static void renderCategoryActions(KeyBindsScreen screen, GuiGraphics graphics, int mouseX, int mouseY) {
        ClipBounds clip = controlsListClipBounds(screen);
        if (clip == null) return;
        Component tooltip = null;
        graphics.enableScissor(clip.left(), clip.top(), clip.right(), clip.bottom());
        for (RowAction action : positionControlsRowActions(screen)) {
            if (action.categoryId() == null) continue;
            renderRowAction(graphics, action, mouseX, mouseY);
            if (clip.contains(mouseX, mouseY) && action.contains(mouseX, mouseY)) tooltip = action.tooltip();
        }
        graphics.disableScissor();
        if (tooltip != null) graphics.renderComponentTooltip(Minecraft.getInstance().font, java.util.List.of(tooltip), mouseX, mouseY);
    }

    private static int listField(Object list, String name, int fallback) {
        try {
            Field field = ControlsScreenBridge.field(list.getClass(), name);
            field.setAccessible(true);
            return ((Number) field.get(list)).intValue();
        } catch (ReflectiveOperationException ignored) {
            return fallback;
        }
    }

    private static void addCategoryActions(KeyBindsScreen screen, Object list, List<?> entries, int index, List<RowAction> actions) {
        if (index + 1 >= entries.size()) return;
        try {
            // A category header precedes its first key row; identify it by that row's real category.
            var first = entries.get(index + 1);
            var mapping = ControlsScreenBridge.mappingField(first);
            if (mapping == null) return;
            String category = ViewBoardKeybindRules.categoryString(mapping);
            int top = intMethod(list, "getRowTop", index, Integer.MIN_VALUE);
            int bottom = intMethod(list, "getRowBottom", index, Integer.MIN_VALUE);
            int listTop = intMethod(list, "getY", listField(list, "y0", 0));
            int listBottom = intMethod(list, "getBottom", listField(list, "y1", Integer.MAX_VALUE));
            if (top == Integer.MIN_VALUE || bottom == Integer.MIN_VALUE || bottom <= listTop || top >= listBottom) return;
            Component label = ViewBoardKeybindRules.categoryLabel(category);
            var title = ControlsScreenBridge.categoryTitleBounds(entries.get(index), label, screen.width / 2, bottom);
            int y = title.y() - rowActionTextOffset(16);
            int buttonCount = (RULES.config().groupsEnabled() ? 1 : 0) + (RULES.config().ignoreEnabled() ? 1 : 0);
            int buttonsWidth = buttonCount * 16 + Math.max(0, buttonCount - 1) * 2;
            int groupX = title.x() - 6 - buttonsWidth;
            int ignoreX = groupX + (RULES.config().groupsEnabled() ? 18 : 0);
            if (RULES.config().groupsEnabled()) actions.add(new RowAction(null, RowActionType.GROUP,
                groupX, y, 16, 16, Component.literal("G"), Component.translatable("viewboard.category.group", label), category));
            if (RULES.config().ignoreEnabled()) {
                boolean ignored = RULES.categoryIgnored(category);
                actions.add(new RowAction(null, RowActionType.IGNORE, ignoreX, y, 16, 16,
                    Component.literal(ignored ? "!" : "I"), Component.translatable(ignored
                        ? "viewboard.category.unignore" : "viewboard.category.ignore", label), category));
            }
        } catch (ReflectiveOperationException ignored) {
            // Empty headers and non-key list entries have no bulk actions.
        }
    }

    private static List<RowAction> positionControlsRowActions(KeyBindsScreen screen) {
        if (!RULES.config().controlsRowButtonsVisible()) {
            return List.of();
        }
        Object list;
        try {
            Object rawList = ControlsScreenBridge.keyBindsList(screen);
            if (rawList == null) {
                return List.of();
            }
            list = rawList;
        } catch (Exception ignored) {
            return List.of();
        }

        RULES.ensureLoaded();
        List<RowAction> actions = CONTROLS_ROW_ACTIONS.computeIfAbsent(screen, unused -> new ArrayList<>());
        actions.clear();

        int listY = intMethod(list, "getY", listField(list, "y0", 0));
        int listBottom = intMethod(list, "getBottom", listField(list, "y1", screen.height));
        int listLeft = intMethod(list, "getRowLeft", 0);
        List<?> entries = listChildren(list);
        for (int index = 0; index < entries.size(); index++) {
            Object entry = entries.get(index);
            try {
                net.minecraft.client.KeyMapping mapping;
                try {
                    mapping = ControlsScreenBridge.mappingField(entry);
                } catch (NoSuchFieldException categoryRow) {
                    addCategoryActions(screen, list, entries, index, actions);
                    continue;
                }
                if (mapping == null) {
                    continue;
                }

                Button changeButton = ControlsScreenBridge.buttonField(entry, "changeButton", "btnChangeKeyBinding");
                Button resetButton = ControlsScreenBridge.buttonField(entry, "resetButton", "btnResetKeyBinding");
                int rowTop = intMethod(list, "getRowTop", index, Integer.MIN_VALUE);
                int rowBottom = intMethod(list, "getRowBottom", index, Integer.MIN_VALUE);
                if (rowTop == Integer.MIN_VALUE || rowBottom == Integer.MIN_VALUE) {
                    rowTop = intMethod(entry, "getY", Integer.MIN_VALUE);
                    int rowHeight = intMethod(entry, "getHeight", Math.max(changeButton.getHeight(), resetButton.getHeight()));
                    if (rowTop == Integer.MIN_VALUE) {
                        rowTop = changeButton.getY();
                    }
                    if (rowHeight <= 0) {
                        rowHeight = 20;
                    }
                    rowBottom = rowTop + rowHeight;
                }
                if (rowTop <= 0 || rowBottom < listY || rowTop > listBottom) {
                    continue;
                }

                int iconW = 16;
                int gap = 2;

                // Prefer vanilla's own button Y for perfect alignment (it is set during KeyEntry.renderContent()).
                int y = changeButton.getY();
                if (y <= 0) {
                    y = rowTop;
                }
                y += Math.max(0, (changeButton.getHeight() - iconW) / 2);
                int changeX = changeButton.getX();

                int ignoreX = changeX - gap - iconW;
                int groupX = RULES.config().ignoreEnabled() ? ignoreX - gap - iconW : ignoreX;

                if (ignoreX + iconW > changeX - 1) {
                    continue;
                }

                boolean ignored = RULES.isIgnored(mapping);
                if (RULES.config().groupsEnabled()) {
                    actions.add(new RowAction(mapping, RowActionType.GROUP, groupX, y, iconW, iconW, Component.literal("G"), KeybindTooltips.groupButtonTooltip(mapping)));
                }
                if (RULES.config().ignoreEnabled()) {
                    actions.add(new RowAction(
                        mapping,
                        RowActionType.IGNORE,
                        ignoreX,
                        y,
                        iconW,
                        iconW,
                        Component.literal(ignored ? "!" : "I"),
                        ignored
                            ? Component.translatable("viewboard.controls.button.ignore_on")
                            : Component.translatable("viewboard.controls.button.ignore_off")
                    ));
                }
            } catch (Exception ignored) {
                // Keep rendering even if one entry changed shape.
            }
        }
        return actions;
    }

    private static Component widthButtonMessage() {
        ControlsListWidthMode mode = RULES.controlsListWidthMode();
        return Component.translatable("viewboard.controls.width", Component.translatable(mode.translationKey()));
    }

    private static void refreshControlsListLayout(KeyBindsScreen screen) {
        try {
            Object rawList = ControlsScreenBridge.keyBindsList(screen);
            if (rawList instanceof KeyBindsList list) {
                list.updateSize(list.getWidth(), list.getHeight(), intMethod(list, "getY", listField(list, "y0", 0)), intMethod(list, "getBottom", listField(list, "y1", screen.height)));
                list.resetMappingAndUpdateButtons();
            }
        } catch (Exception ignored) {
            // Best-effort UI refresh only.
        }
    }

    private static ClipBounds controlsListClipBounds(KeyBindsScreen screen) {
        try {
            Object list = ControlsScreenBridge.keyBindsList(screen);
            if (list == null) {
                return null;
            }

            int left = intMethod(list, "getX", listField(list, "x0", 0));
            int top = intMethod(list, "getY", listField(list, "y0", 0));
            int right = intMethod(list, "getRight", listField(list, "x1", screen.width));
            int bottom = intMethod(list, "getBottom", listField(list, "y1", screen.height));
            if (right <= left || bottom <= top) {
                return null;
            }
            return new ClipBounds(left, top, right, bottom);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Component hoveredChangeButtonTooltip(KeyBindsScreen screen, ClipBounds clipBounds, int mouseX, int mouseY) {
        if (!RULES.config().rulesEnabled()) {
            return null;
        }
        if (!clipBounds.contains(mouseX, mouseY)) {
            return null;
        }

        try {
            Object rawList = ControlsScreenBridge.keyBindsList(screen);
            if (rawList == null) {
                return null;
            }

            RULES.ensureLoaded();
            RULES.syncRuntimeState();
            List<ViewBoardKeybindRules.KeyBindingState> states = RULES.collectBindingStates();
            for (Object entry : listChildren(rawList)) {
                KeyMapping mapping = ControlsScreenBridge.mappingField(entry);
                if (mapping == null) {
                    continue;
                }
                Button changeButton = ControlsScreenBridge.buttonField(entry, "changeButton", "btnChangeKeyBinding");
                if (mouseX >= changeButton.getX() && mouseX < changeButton.getX() + changeButton.getWidth()
                    && mouseY >= changeButton.getY() && mouseY < changeButton.getY() + changeButton.getHeight()) {
                    return ControlsScreenBridge.createTooltip(mapping, ControlsScreenBridge.hasEffectiveConflict(mapping, states), states);
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // Best-effort hover tooltip only.
        }
        return null;
    }

    private static void renderVisibleChangeButtons(KeyBindsScreen screen, GuiGraphics graphics, ClipBounds clipBounds, int mouseX, int mouseY, float partialTick) {
        try {
            Object rawList = ControlsScreenBridge.keyBindsList(screen);
            if (rawList == null) {
                return;
            }
            for (Object entry : listChildren(rawList)) {
                if (ControlsScreenBridge.mappingField(entry) == null) {
                    continue;
                }
                Button changeButton = ControlsScreenBridge.buttonField(entry, "changeButton", "btnChangeKeyBinding");
                int y = changeButton.getY();
                if (y + changeButton.getHeight() > clipBounds.top() && y < clipBounds.bottom()) {
                    changeButton.render(graphics, mouseX, mouseY, partialTick);
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // Best-effort redraw only.
        }
    }

    private static void renderRowAction(GuiGraphics graphics, RowAction action, int mouseX, int mouseY) {
        boolean hovered = action.contains(mouseX, mouseY);
        int fill = hovered ? 0xFF4A5568 : 0xFF242A33;
        int border = hovered ? 0xFFFFFFFF : 0xFF7A8493;
        graphics.fill(action.x(), action.y(), action.x() + action.width(), action.y() + action.height(), fill);
        graphics.fill(action.x(), action.y(), action.x() + action.width(), action.y() + 1, border);
        graphics.fill(action.x(), action.y() + action.height() - 1, action.x() + action.width(), action.y() + action.height(), border);
        graphics.fill(action.x(), action.y(), action.x() + 1, action.y() + action.height(), border);
        graphics.fill(action.x() + action.width() - 1, action.y(), action.x() + action.width(), action.y() + action.height(), border);

        // Account for the font's trailing spacing so the visible letter is centered.
        int textX = action.x() + (action.width() - Minecraft.getInstance().font.width(action.label())) / 2 + 1;
        int textY = action.y() + rowActionTextOffset(action.height());
        graphics.drawString(Minecraft.getInstance().font, action.label(), textX, textY, 0xFFFFFFFF, false);
    }

    private static int rowActionTextOffset(int height) {
        return (height - Minecraft.getInstance().font.lineHeight) / 2 + 1;
    }

    private static void performRowAction(KeyBindsScreen screen, RowAction action) {
        if (action.categoryId() != null) {
            if (action.type() == RowActionType.GROUP) {
                Minecraft.getInstance().setScreen(GroupEditorScreen.forCategory(screen, action.categoryId()));
            } else {
                RULES.setCategoryIgnored(action.categoryId(), !RULES.categoryIgnored(action.categoryId()));
                refreshControlsListLayout(screen);
            }
            return;
        }
        switch (action.type()) {
            case GROUP -> Minecraft.getInstance().setScreen(new GroupEditorScreen(screen, action.mapping()));
            case IGNORE -> {
                RULES.setIgnored(action.mapping(), !RULES.isIgnored(action.mapping()));
                refreshControlsListLayout(screen);
            }
        }
    }

    private static java.util.List<?> listChildren(Object list) {
        if (list instanceof KeyBindsList nativeList) return nativeList.children();
        try {
            Object value = list.getClass().getMethod("children").invoke(list);
            return value instanceof java.util.List<?> children ? children : java.util.List.of();
        } catch (ReflectiveOperationException ignored) {
            return java.util.List.of();
        }
    }

    private static int intMethod(Object target, String name, int fallback) {
        Integer mapped = ControlsScreenBridge.listMetric(target, name);
        if (mapped != null) return mapped;
        try {
            Object value = target.getClass().getMethod(name).invoke(target);
            return value instanceof Number number ? number.intValue() : fallback;
        } catch (ReflectiveOperationException ignored) {
            return fallback;
        }
    }

    private static int intMethod(Object target, String name, int argument, int fallback) {
        if (target instanceof com.mx.viewboard.client.mixin.SelectionListAccessor access) {
            if (name.equals("getRowTop")) return access.viewboard$rowTop(argument);
            if (name.equals("getRowBottom")) return access.viewboard$rowBottom(argument);
        }
        Class<?> current = target.getClass();
        while (current != null) {
            try {
                var method = current.getDeclaredMethod(name, int.class);
                method.setAccessible(true);
                Object value = method.invoke(target, argument);
                return value instanceof Number number ? number.intValue() : fallback;
            } catch (ReflectiveOperationException ignored) {
                current = current.getSuperclass();
            }
        }
        return fallback;
    }

    private enum RowActionType {
        GROUP,
        IGNORE
    }

    private record RowAction(KeyMapping mapping, RowActionType type, int x, int y, int width, int height, Component label, Component tooltip, String categoryId) {
        private RowAction(net.minecraft.client.KeyMapping mapping, RowActionType type, int x, int y, int width, int height, Component label, Component tooltip) {
            this(mapping, type, x, y, width, height, label, tooltip, null);
        }
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
        }
    }

    private record ClipBounds(int left, int top, int right, int bottom) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= this.left && mouseX < this.right && mouseY >= this.top && mouseY < this.bottom;
        }
    }
}
