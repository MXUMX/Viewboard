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
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;

/** Loader-specific metadata and a session cache; no resource I/O occurs on subsequent hovers. */
public final class KeybindModNames {
    private static final Map<String, Component> LABELS = new HashMap<>();

    private KeybindModNames() {}

    public static Component modName(KeyMapping mapping) {
        return LABELS.computeIfAbsent(mapping.getName(), ignored -> Holder.RESOLVER
            .resolve(mapping.getName(), ViewBoardKeybindRules.categoryString(mapping))
            .<Component>map(Component::literal)
            .orElseGet(() -> Component.translatable("viewboard.tooltip.unknown_mod"))).copy();
    }

    private static KeybindModResolver createResolver() {
        Map<String, String> names = new HashMap<>();
        names.put("minecraft", "Minecraft");
        var mods = ModList.get().getMods();
        for (var mod : mods) {
            names.put(mod.getModId(), mod.getDisplayName());
        }
        KeybindModResolver resolver = new KeybindModResolver(names);
        registerLegacyContainers(resolver);
        Set<String> keybindIds = Arrays.stream(Minecraft.getInstance().options.keyMappings)
            .map(KeyMapping::getName).collect(Collectors.toSet());
        indexMinecraftBindings(resolver, keybindIds);
        Set<Path> indexedRoots = new HashSet<>();
        for (var modFile : ModList.get().getModFiles()) {
            Path root = modFile.getFile().getFilePath();
            if (!modFile.getMods().isEmpty() && indexedRoots.add(root)) {
                resolver.indexMod(root, modFile.getMods().get(0).getModId(), keybindIds);
            }
        }
        return resolver;
    }

    private static void registerLegacyContainers(KeybindModResolver resolver) {
        var files = ModList.get().getModFiles();
        for (var child : files) {
            var filesystem = child.getFile().getFilePath().getFileSystem();
            if (!filesystem.provider().getScheme().equals("jij")) {
                continue;
            }
            try {
                // Legacy Forge exposes nesting via its jar-in-jar filesystem rather than ModFile metadata.
                Path source = (Path) filesystem.getClass().getMethod("getTarget").invoke(filesystem);
                for (var parent : files) {
                    if (parent != child && parent.getFile().findResource("").getFileSystem() == source.getFileSystem()) {
                        var parentIds = parent.getMods().stream().map(mod -> mod.getModId()).toList();
                        for (var mod : child.getMods()) {
                            resolver.registerContainer(mod.getModId(), parentIds);
                        }
                    }
                }
            } catch (ReflectiveOperationException ignored) {
                // An unsupported filesystem retains the nested mod's own name.
            }
        }
    }

    static void indexMinecraftBindings(KeybindModResolver resolver, Set<String> keybindIds) {
        // Read from the Minecraft module, as Language itself does; mod modules cannot see this resource.
        try (var stream = Language.class.getResourceAsStream("/assets/minecraft/lang/en_us.json")) {
            if (stream != null) {
                try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    resolver.indexLanguage("minecraft", reader, keybindIds);
                }
            }
        } catch (java.io.IOException | com.google.gson.JsonParseException ignored) {
            // Namespace/category lookup still works without this resource.
        }
    }

    private static final class Holder {
        private static final KeybindModResolver RESOLVER = createResolver();
    }
}
