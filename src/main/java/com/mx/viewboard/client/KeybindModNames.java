package com.mx.viewboard.client;

import com.mx.viewboard.client.keybind.KeybindModResolver;
import com.mx.viewboard.client.keybind.ViewBoardKeybindRules;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraftforge.fml.ModList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Loader-specific metadata and a session cache; no resource I/O occurs on subsequent hovers. */
public final class KeybindModNames {
    private static final Map<String, Component> LABELS = new HashMap<>();

    private KeybindModNames() {}

    public static Component conflictLabel(KeyMapping mapping) {
        Component owner = LABELS.computeIfAbsent(mapping.getName(), ignored -> Holder.RESOLVER
            .resolve(mapping.getName(), ViewBoardKeybindRules.categoryString(mapping))
            .<Component>map(Component::literal)
            .orElseGet(() -> Component.translatable("viewboard.tooltip.unknown_mod")));
        return Component.translatable(mapping.getName())
            .append(Component.literal(" [").append(owner).append("]").withStyle(ChatFormatting.GRAY));
    }

    private static KeybindModResolver createResolver() {
        Map<String, String> names = new HashMap<>();
        names.put("minecraft", "Minecraft");
        var mods = ModList.get().getMods();
        for (var mod : mods) {
            names.put(mod.getModId(), mod.getDisplayName());
        }
        KeybindModResolver resolver = new KeybindModResolver(names);
        Set<String> keybindIds = Arrays.stream(Minecraft.getInstance().options.keyMappings)
            .map(KeyMapping::getName).collect(Collectors.toSet());
        // The original Minecraft resource identifies vanilla bindings even in modded categories.
        try (var stream = KeybindModNames.class.getResourceAsStream("/assets/minecraft/lang/en_us.json")) {
            if (stream != null) {
                try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    resolver.indexLanguage("minecraft", reader, keybindIds);
                }
            }
        } catch (java.io.IOException | com.google.gson.JsonParseException ignored) {
            // Namespace/category lookup still works without this resource.
        }
        Set<Path> indexedRoots = new HashSet<>();
        for (var modFile : ModList.get().getModFiles()) {
            Path root = modFile.getFile().getFilePath();
            if (!modFile.getMods().isEmpty() && indexedRoots.add(root)) {
                resolver.indexMod(root, modFile.getMods().get(0).getModId(), keybindIds);
            }
        }
        return resolver;
    }

    private static final class Holder {
        private static final KeybindModResolver RESOLVER = createResolver();
    }
}
