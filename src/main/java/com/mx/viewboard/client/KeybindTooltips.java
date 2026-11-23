package com.mx.viewboard.client;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

/** A restrained, shared palette for controls and Keyboard View hover tooltips. */
public final class KeybindTooltips {
    private static final int TEXT = 0xE6E8EC;
    private static final int SECONDARY = 0xADB4BF;
    private static final int IGNORED = 0x9DA5AF;
    private static final int GROUP = 0xB7C5D8;
    private static final int CONFLICT = 0xE3B4AB;

    private KeybindTooltips() {}

    public static List<FormattedCharSequence> wrap(Font font, List<Component> lines, int screenWidth) {
        int width = Math.max(1, Math.min(170, screenWidth - 24));
        return lines.stream().flatMap(line -> font.split(line, width).stream()).toList();
    }

    public static MutableComponent bindingLabel(KeyMapping mapping, boolean ignored) {
        return Component.translatable(mapping.getName())
            .withStyle(style -> style.withColor(ignored ? IGNORED : TEXT))
            .append(Component.literal(" [").append(KeybindModNames.modName(mapping)).append("]")
                .withStyle(style -> style.withColor(ignored ? IGNORED : SECONDARY)));
    }

    public static MutableComponent ignored() {
        return Component.translatable("viewboard.tooltip.ignored")
            .withStyle(style -> style.withColor(IGNORED));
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
