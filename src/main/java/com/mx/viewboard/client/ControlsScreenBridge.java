package com.mx.viewboard.client;

import com.mx.viewboard.client.mixin.LegacySelectionBoundsAccessor;
import com.mx.viewboard.client.mixin.SelectionListAccessor;
import com.mx.viewboard.client.mixin.KeyEntryAccessor;
import com.mx.viewboard.client.mixin.KeyBindsScreenAccessor;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import com.mx.viewboard.client.keybind.ViewBoardConflictHooks;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

public final class ControlsScreenBridge {
    private static final ViewBoardKeybindRules RULES = ViewBoardKeybindRules.getInstance();

    /** Measure the visible title text, excluding the focus widget's padding. */
    public static com.mx.viewboard.client.tooltip.PopupViewport.Rect categoryTitleBounds(
        Object entry, Component label, int centerX, int rowBottom) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        if (entry instanceof KeyBindsList.Entry header) {
            for (var child : header.children()) {
                if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget
                    && widget.getMessage().getString().equals(label.getString())) {
                    int textWidth = font.width(widget.getMessage());
                    return new com.mx.viewboard.client.tooltip.PopupViewport.Rect(
                        widget.getX() + (widget.getWidth() - textWidth) / 2,
                        widget.getY() + (widget.getHeight() - font.lineHeight) / 2,
                        textWidth, font.lineHeight);
                }
            }
        }
        int width = font.width(label);
        // Older lists draw their category text at the bottom of the row's padded content.
        return new com.mx.viewboard.client.tooltip.PopupViewport.Rect(centerX - width / 2,
            rowBottom - 4 - font.lineHeight - 1, width, font.lineHeight);
    }

    public static KeyBindsList keyBindsList(KeyBindsScreen screen) throws ReflectiveOperationException {
        if (screen instanceof KeyBindsScreenAccessor access) return access.viewboard$keyBindsList();
        Field field = field(screen.getClass(), "keyBindsList");
        field.setAccessible(true);
        return (KeyBindsList) field.get(screen);
    }

    public static Integer listMetric(Object target, String name) {
        if (!(target instanceof KeyBindsList list)) return null;
        if (!(target instanceof LegacySelectionBoundsAccessor bounds)) return null;
        return switch (name) {
            case "getX" -> bounds.viewboard$left();
            case "getY" -> bounds.viewboard$top();
            case "getRight" -> bounds.viewboard$right();
            case "getBottom" -> bounds.viewboard$bottom();
            case "getRowLeft" -> target instanceof SelectionListAccessor access ? access.viewboard$rowLeft() : null;
            default -> null;
        };
    }

    private ControlsScreenBridge() {}

    /** Resolve the visible hovered row directly, independent of native tooltip timers/caches. */
    public static boolean offerHoveredTooltip(KeyBindsScreen screen, int mouseX, int mouseY) {
        if (screen.selectedKey != null || !RULES.config().rulesEnabled()) return false;
        try {
            Object rawList = keyBindsList(screen);
            if (!(rawList instanceof KeyBindsList list) || !list.isMouseOver(mouseX, mouseY)) return false;
            int index = 0;
            for (Object entry : list.children()) {
                int row = index++;
                Integer top = rowBoundary(list, "getRowTop", row);
                Integer bottom = rowBoundary(list, "getRowBottom", row);
                if (top == null || bottom == null || mouseY < top || mouseY >= bottom) continue;
                try {
                    KeyMapping mapping = mappingField(entry);
                    if (mapping == null) continue;
                    Button button = buttonField(entry, "changeButton", "btnChangeKeyBinding");
                    var bounds = com.mx.viewboard.client.tooltip.ViewBoardPopup.bounds(button);
                    if (button.visible && bounds.contains(mouseX, mouseY)) {
                        com.mx.viewboard.client.tooltip.ViewBoardPopup.offer(screen, mapping.getName(),
                            KeybindTooltips.forMapping(mapping, RULES.collectBindingStates()), bounds);
                        break;
                    }
                } catch (ReflectiveOperationException ignored) {
                    // Category rows have no mapping or change button.
                }
            }
            return true;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static Integer rowBoundary(Object list, String name, int row) throws ReflectiveOperationException {
        if (list instanceof SelectionListAccessor access) return name.equals("getRowTop")
            ? access.viewboard$rowTop(row) : access.viewboard$rowBottom(row);
        for (Class<?> type = list.getClass(); type != null; type = type.getSuperclass()) {
            try {
                var method = type.getDeclaredMethod(name, int.class);
                method.setAccessible(true);
                return ((Number) method.invoke(list, row)).intValue();
            } catch (NoSuchMethodException ignored) {
                // Selection-list implementations can inherit their row geometry.
            }
        }
        return null;
    }

    public static void decorate(KeyBindsScreen screen) {
        if (!RULES.config().rulesEnabled()) {
            return;
        }
        RULES.ensureLoaded();
        RULES.syncRuntimeState();
        List<ViewBoardKeybindRules.KeyBindingState> states = RULES.collectBindingStates();

        try {
            Object rawList = keyBindsList(screen);

            if (!(rawList instanceof KeyBindsList keyBindsList)) {
                return;
            }

            for (Object entry : keyBindsList.children()) {
                decorateEntry(screen, entry, states);
            }

        } catch (Exception e) {
            // Never crash UI.
            // Rendering hooks call this frequently, so avoid noisy stacktraces.
        }
    }

    private static void decorateEntry(KeyBindsScreen screen, Object entry, List<ViewBoardKeybindRules.KeyBindingState> states) {
        try {
            KeyMapping mapping = mappingField(entry);
            if (mapping == null) return;
            Button changeButton = buttonField(entry, "changeButton", "btnChangeKeyBinding");
            boolean collision = hasEffectiveConflict(mapping, states);
            if (entry instanceof KeyEntryAccessor access) {
                access.viewboard$setCollision(collision);
            } else {
                try {
                    Field collisionField = field(entry.getClass(), "hasCollision");
                    collisionField.setAccessible(true);
                    collisionField.setBoolean(entry, collision);
                } catch (NoSuchFieldException ignored) {
                    // Optional replacement rows can keep their own collision presentation.
                }
            }

            applyButtonPresentation(screen, mapping, changeButton, collision, states);

        } catch (Exception e) {
            // Never crash UI; avoid noisy logs for render-time reflection.
        }
    }

    public static boolean hasEffectiveConflict(KeyMapping mapping, List<ViewBoardKeybindRules.KeyBindingState> states) {
        if (mapping.isUnbound()) {
            return false;
        }
        if (ViewBoardConflictHooks.isIgnored(mapping)) {
            return false;
        }

        ViewBoardKeybindRules.KeyBindingState state = states.stream()
            .filter(candidate -> Objects.equals(candidate.keybindId(), mapping.getName()))
            .findFirst()
            .orElse(null);

        if (state == null) {
            return false;
        }

        for (ViewBoardKeybindRules.KeyBindingState other : states) {
            if (Objects.equals(other.keybindId(), state.keybindId()) || other.ignored()) {
                continue;
            }

            if ((!Objects.equals(other.groupId(), state.groupId()) || state.groupId() == null)
                && ViewBoardConflictHooks.conflictsVisible(mapping, other.mapping())) {
                return true;
            }
        }

        return false;
    }

    public static void applyButtonPresentation(KeyBindsScreen screen, KeyMapping mapping, Button changeButton, boolean collision, List<ViewBoardKeybindRules.KeyBindingState> states) {
        if (screen.selectedKey != null) {
            changeButton.setTooltip(null);
            if (screen.selectedKey == mapping) {
                com.mx.viewboard.client.tooltip.ViewBoardPopup.noteBinding(screen, mapping.getName(), changeButton);
            }
        } else {
            changeButton.setTooltip(KeybindTooltips.createTooltip(KeybindTooltips.forMapping(mapping, states),
                screen, changeButton, mapping.getName()));
        }

        if (screen.selectedKey == mapping) {
            changeButton.setMessage(Component.literal("> ")
                .append(formatKeyMessage(mapping, collision, states).copy().withStyle(ChatFormatting.WHITE, ChatFormatting.UNDERLINE))
                .append(" <")
                .withStyle(ChatFormatting.YELLOW));
            return;
        }

        changeButton.setMessage(formatKeyMessage(mapping, collision, states));
    }

    public static Component formatKeyMessage(KeyMapping mapping, boolean collision, List<ViewBoardKeybindRules.KeyBindingState> states) {
        Component baseMessage = mapping.getTranslatedKeyMessage();
        var state = states.stream().filter(candidate -> candidate.keybindId().equals(mapping.getName())).findFirst();
        if (state.isPresent()) {
            var key = state.get().effectiveKey();
            if (!key.displayName().getString().equals(key.toInputKey().getDisplayName().getString())) {
                baseMessage = ViewBoardKeybindRules.displayBindingMessage(key, state.get().effectiveModifier());
            }
        }
        if (!collision) {
            return baseMessage;
        }

        return Component.literal("[")
            .append(baseMessage.copy().withStyle(ChatFormatting.WHITE))
            .append("]")
            .withStyle(ChatFormatting.RED);
    }

    public static Component createTooltip(KeyMapping mapping, boolean collision, List<ViewBoardKeybindRules.KeyBindingState> states) {
        return KeybindTooltips.forMapping(mapping, states).message();
    }

    public static Component entryName(Object entry, KeyMapping mapping) throws ReflectiveOperationException {
        if (entry instanceof KeyEntryAccessor access) return access.viewboard$name();
        Field name = field(entry.getClass(), "name");
        name.setAccessible(true);
        Object value = name.get(entry);
        return value instanceof Component component ? component : Component.translatable(mapping.getName());
    }

    public static KeyMapping mappingField(Object entry) throws ReflectiveOperationException {
        if (entry instanceof KeyEntryAccessor access) return access.viewboard$mapping();
        Field field = field(entry.getClass(), "key", "keyMapping");
        field.setAccessible(true);
        Object value = field.get(entry);
        return value instanceof KeyMapping mapping ? mapping : null;
    }

    public static Button buttonField(Object entry, String... names) throws ReflectiveOperationException {
        if (entry instanceof KeyEntryAccessor access) {
            for (String name : names) {
                if (name.equals("changeButton") || name.equals("btnChangeKeyBinding")) return access.viewboard$changeButton();
                if (name.equals("resetButton") || name.equals("btnResetKeyBinding")) return access.viewboard$resetButton();
            }
        }
        Field field = field(entry.getClass(), names);
        field.setAccessible(true);
        return (Button) field.get(entry);
    }

    public static Field field(Class<?> type, String... names) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            for (String name : names) {
                try {
                    return current.getDeclaredField(name);
                } catch (NoSuchFieldException ignored) {
                    // try next alias/superclass
                }
            }
            current = current.getSuperclass();
        }
        throw new NoSuchFieldException(String.join("/", names));
    }
}
