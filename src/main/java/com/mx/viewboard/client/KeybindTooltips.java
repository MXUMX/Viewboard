package com.mx.viewboard.client;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

/** A restrained, shared palette for controls and Keyboard View hover tooltips. */
public final class KeybindTooltips {
    private static final Map<Tooltip, Component> OWNED_TOOLTIPS = new WeakHashMap<>();
    private static final int TEXT = 0xE6E8EC;
    private static final int SECONDARY = 0xADB4BF;
    private static final int IGNORED = 0x9DA5AF;
    private static final int GROUP = 0xB7C5D8;
    private static final int CONFLICT = 0xE3B4AB;

    private KeybindTooltips() {}

    public static List<FormattedCharSequence> wrap(Font font, List<Component> lines, int screenWidth) {
        int width = Math.max(1, Math.min(320, screenWidth - 24));
        return lines.stream().flatMap(line -> font.split(line, width).stream()).toList();
    }

    public static Tooltip createTooltip(Component message) {
        Tooltip tooltip = Tooltip.create(message);
        OWNED_TOOLTIPS.put(tooltip, message);
        return tooltip;
    }

    public static List<FormattedCharSequence> ownedTooltipLines(Tooltip tooltip, Minecraft minecraft) {
        Component message = OWNED_TOOLTIPS.get(tooltip);
        return message == null ? null : wrap(minecraft.font, List.of(message), minecraft.getWindow().getGuiScaledWidth());
    }

    public static MutableComponent joinBindings(List<Component> bindings, boolean compact) {
        MutableComponent joined = Component.empty();
        for (int i = 0; i < bindings.size(); i++) {
            if (i > 0) {
                joined.append(secondary(Component.literal(compact ? ", " : "\n")));
            }
            joined.append(bindings.get(i));
        }
        return joined;
    }

    public static MutableComponent bindingLabel(KeyMapping mapping, boolean ignored) {
        return Component.translatable(mapping.getName())
            .withStyle(style -> style.withColor(ignored ? IGNORED : TEXT).withItalic(ignored).withBold(false))
            .append(Component.literal(" [").append(KeybindModNames.modName(mapping)).append("]")
                .withStyle(style -> style.withColor(ignored ? IGNORED : SECONDARY).withItalic(ignored).withBold(false)));
    }

    public static MutableComponent ignored() {
        return Component.translatable("viewboard.tooltip.ignored")
            .withStyle(style -> style.withColor(IGNORED).withItalic(true).withBold(false));
    }

    public static MutableComponent group(String name, boolean ignored) {
        return Component.translatable("viewboard.tooltip.group", Component.literal(name))
            .withStyle(style -> style.withColor(ignored ? IGNORED : GROUP));
    }

    public static MutableComponent tag(Component text) {
        return secondary(Component.literal(" [").append(text).append("]"));
    }

    public static MutableComponent secondary(MutableComponent text) {
        return text.withStyle(style -> style.withColor(SECONDARY));
    }

    public static MutableComponent summary(MutableComponent text, boolean conflict) {
        return text.withStyle(style -> style.withColor(conflict ? CONFLICT : SECONDARY));
    }
}
