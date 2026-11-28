package com.mx.viewboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mx.viewboard.client.keybind.SerializedKey;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import com.mx.viewboard.client.tooltip.PopupViewport;
import com.mx.viewboard.client.tooltip.ViewBoardPopup;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

/** One content builder and restrained palette for both keybinding hover surfaces. */
public final class KeybindTooltips {
    private static final Map<Tooltip, OwnedTooltip> OWNED_TOOLTIPS = new WeakHashMap<>();
    private static final int TEXT = 0xFFFFFF;
    private static final int SECONDARY = 0xADB4BF;
    private static final int GROUP = 0xB7C5D8;
    private static final int CONFLICT = 0xE3B4AB;

    private KeybindTooltips() {}

    public record Content(Component title, List<Component> headerDetails, List<Component> body) {
        public Content(Component title, List<Component> body) {
            this(title, List.of(), body);
        }

        public Component message() {
            MutableComponent message = title.copy();
            for (Component line : headerDetails) message.append("\n").append(line);
            for (Component line : body) message.append("\n").append(line);
            return message;
        }
    }

    public static Content forMapping(KeyMapping mapping, List<ViewBoardKeybindRules.KeyBindingState> states) {
        var current = states.stream().filter(state -> state.keybindId().equals(mapping.getName())).findFirst();
        if (current.isEmpty()) return new Content(mapping.getTranslatedKeyMessage(), List.of(bindingLabel(mapping)));
        var key = current.get().effectiveKey();
        Content content = forKey(key, key.isUnknown() ? List.of(current.get()) : states, current.get());
        MutableComponent suffix = modifierSuffix(current.get());
        return suffix.getString().isBlank() ? content
            : new Content(content.title().copy().append(suffix), content.headerDetails(), content.body());
    }

    public static Content forKey(SerializedKey key, List<ViewBoardKeybindRules.KeyBindingState> states) {
        return forKey(key, states, null);
    }

    private static Content forKey(SerializedKey key, List<ViewBoardKeybindRules.KeyBindingState> states,
                                  ViewBoardKeybindRules.KeyBindingState hoveredBinding) {
        var matching = states.stream().filter(state -> state.effectiveKey().equals(key))
            .sorted(Comparator.comparing(ViewBoardKeybindRules.KeyBindingState::ignored)
                .thenComparing(state -> KeybindModNames.modName(state.mapping()).getString(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(state -> Component.translatable(state.keybindId()).getString(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ViewBoardKeybindRules.KeyBindingState::keybindId))
            .toList();
        List<Component> body = new ArrayList<>();
        var context = hoveredBinding != null ? hoveredBinding : matching.size() == 1 ? matching.get(0) : null;
        String standaloneGroupBinding = context != null && context.groupName() != null ? context.keybindId() : null;
        List<Component> headerDetails = standaloneGroupBinding == null ? List.of()
            : List.of(group(context.groupName(), context.ignored()));
        if (matching.isEmpty()) {
            body.add(secondary(Component.translatable("viewboard.tooltip.unused")));
        } else {
            if (matching.size() > 1) {
                var summary = ViewBoardKeybindRules.summarizeBindings(matching).get(key);
                body.add(summary(Component.translatable("viewboard.tooltip.multiple", matching.size()),
                    summary != null && summary.conflict()));
            }
            List<Component> activeLabels = new ArrayList<>();
            List<Component> ignoredLabels = new ArrayList<>();
            for (var state : matching) {
                var label = bindingLabel(state.mapping());
                label.append(modifierSuffix(state));
                if (state.groupName() != null && !state.keybindId().equals(standaloneGroupBinding)) label.append(secondary(Component.literal(" · ")))
                    .append(group(state.groupName(), false));
                (state.ignored() ? ignoredLabels : activeLabels).add(label);
            }
            boolean compact = ViewBoardKeybindRules.getInstance().config().compactTooltips();
            if (!activeLabels.isEmpty()) body.add(joinBindings(activeLabels, compact));
            if (!ignoredLabels.isEmpty()) {
                body.add(secondary(Component.translatable("viewboard.tooltip.ignored_section")));
                body.add(joinBindings(ignoredLabels, compact));
            }
        }
        Component title = key.type() == InputConstants.Type.MOUSE && key.mouseButtonNumber() >= 1 && key.mouseButtonNumber() <= 5
            ? Component.translatable("viewboard.tooltip.mouse_button", Component.translatable("viewboard.mouse." + (key.mouseButtonNumber() - 1)), key.mouseButtonNumber())
            : key.displayName();
        return new Content(title.copy().withStyle(style -> style.withColor(TEXT).withBold(false)), headerDetails, List.copyOf(body));
    }

    public static List<FormattedCharSequence> wrap(Font font, List<Component> lines, int screenWidth) {
        int width = Math.max(1, PopupViewport.wrapWidth(screenWidth));
        return lines.stream().flatMap(line -> font.split(line, width).stream()).toList();
    }

    public static Tooltip createTooltip(Content content, Screen screen, Button button, String id) {
        ViewBoardPopup.updateSource(screen, id, button);
        Tooltip tooltip = Tooltip.create(content.message());
        // Values must not strongly retain the button that owns the weak map's tooltip key.
        OWNED_TOOLTIPS.put(tooltip, new OwnedTooltip(content, new WeakReference<>(screen), new WeakReference<>(button), id));
        return tooltip;
    }

    public static List<FormattedCharSequence> ownedTooltipLines(Tooltip tooltip, Minecraft minecraft) {
        OwnedTooltip owned = OWNED_TOOLTIPS.get(tooltip);
        if (owned == null) return null;
        Screen screen = owned.screen().get();
        Button button = owned.button().get();
        if (screen != null && button != null && minecraft.gui.screen() == screen) {
            ViewBoardPopup.offer(screen, owned.id(), owned.content(), ViewBoardPopup.bounds(button));
        }
        // The common foreground renderer owns drawing; native hover timing/narration stay intact.
        return List.of();
    }

    public static MutableComponent joinBindings(List<Component> bindings, boolean compact) {
        MutableComponent joined = Component.empty();
        for (int i = 0; i < bindings.size(); i++) {
            if (i > 0) joined.append(secondary(Component.literal(compact ? ", " : "\n")));
            joined.append(bindings.get(i));
        }
        return joined;
    }

    private static MutableComponent modifierSuffix(ViewBoardKeybindRules.KeyBindingState state) {
        Component name = ViewBoardKeybindRules.displayModifierName(state.effectiveModifier());
        return name.getString().isBlank() ? Component.empty()
            : secondary(Component.literal(" (").append(additionalKeys(List.of(name))).append(")"));
    }

    /** The popup title already identifies the base key; list only the remaining chord keys. */
    public static MutableComponent additionalKeys(List<Component> keys) {
        MutableComponent joined = Component.empty();
        boolean first = true;
        for (Component key : keys) {
            if (key.getString().isBlank()) continue;
            if (!first) joined.append(" ");
            joined.append("+ ").append(key);
            first = false;
        }
        return joined;
    }

    public static MutableComponent bindingLabel(KeyMapping mapping) {
        return Component.empty()
            .append(Component.literal("[").append(KeybindModNames.modName(mapping)).append("] ")
                .withStyle(style -> style.withColor(GROUP).withItalic(false).withBold(false).withStrikethrough(false)))
            .append(Component.translatable(mapping.getName())
                .withStyle(style -> style.withColor(TEXT).withItalic(false)
                    .withBold(false).withStrikethrough(false)));
    }

    public static Component groupButtonTooltip(KeyMapping mapping) {
        return ViewBoardKeybindRules.getInstance().groupFor(mapping)
            .<Component>map(assigned -> Component.translatable("viewboard.controls.button.group_assigned", assigned.name())
                .withStyle(style -> style.withColor(GROUP).withBold(false)))
            .orElseGet(() -> Component.translatable("viewboard.controls.button.group"));
    }

    public static MutableComponent group(String name, boolean ignored) {
        return Component.translatable("viewboard.tooltip.group", Component.literal(name))
            .withStyle(style -> style.withColor(GROUP).withBold(false).withItalic(false).withStrikethrough(false));
    }

    public static MutableComponent secondary(MutableComponent text) {
        return text.withStyle(style -> style.withColor(SECONDARY));
    }

    public static MutableComponent summary(MutableComponent text, boolean conflict) {
        return text.withStyle(style -> style.withColor(conflict ? CONFLICT : SECONDARY));
    }

    private record OwnedTooltip(Content content, WeakReference<Screen> screen, WeakReference<Button> button, String id) {}
}
