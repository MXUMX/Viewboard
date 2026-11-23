package com.mx.viewboard.client.keybind;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Collection;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipFile;

/** Resolves ownership without assuming that every mod namespaces its keybind IDs. */
public final class KeybindModResolver {
    private static final Set<String> PREFIXES = Set.of(
        "key", "keys", "keybind", "keybinds", "keybinding", "keybindings", "category", "categories"
    );
    private final Map<String, String> modNames;
    private final List<String> modIds;
    private final Map<String, String> translationOwners = new HashMap<>();
    private final Map<String, Set<String>> containerParents = new HashMap<>();

    public KeybindModResolver(Map<String, String> modNames) {
        this.modNames = Map.copyOf(modNames);
        this.modIds = modNames.keySet().stream()
            .sorted(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()))
            .toList();
    }

    public Optional<String> resolve(String keybindId, String category) {
        String owner = translationOwners.get(keybindId);
        if (owner == null) {
            owner = namespaceOwner(keybindId);
        }
        if (owner == null) {
            owner = namespaceOwner(category);
        }
        if (owner == null) {
            // Some mods use their display name directly as the category.
            owner = modIds.stream().filter(id -> modNames.get(id).equalsIgnoreCase(category)).findFirst().orElse(null);
        }
        return owner == null ? Optional.empty() : Optional.ofNullable(modNames.get(containerOwner(owner)));
    }

    /** Records actual containing-mod relationships reported by the loader, not dependencies. */
    public void registerContainer(String modId, Collection<String> parentModIds) {
        Set<String> parents = containerParents.computeIfAbsent(modId, unused -> new HashSet<>());
        parentModIds.stream().filter(modNames::containsKey).forEach(parents::add);
    }

    private String containerOwner(String modId) {
        String current = modId;
        Set<String> visited = new HashSet<>();
        while (visited.add(current)) {
            Set<String> parents = containerParents.getOrDefault(current, Set.of());
            if (parents.isEmpty()) {
                return current;
            }
            if (parents.size() != 1) {
                // A multi-mod container is ambiguous; retain the library's known name.
                return modId;
            }
            current = parents.iterator().next();
        }
        // Broken/cyclic metadata must not produce an arbitrary owner or an endless walk.
        return modId;
    }

    private String namespaceOwner(String identifier) {
        String remaining = identifier.toLowerCase(Locale.ROOT);
        String[] parts = remaining.split("[.:]", -1);
        int start = 0;
        while (start < parts.length && PREFIXES.contains(parts[start])) {
            start++;
        }
        if (start > 0) {
            remaining = String.join(".", java.util.Arrays.copyOfRange(parts, start, parts.length));
        }
        for (String modId : modIds) {
            if (remaining.equals(modId) || remaining.startsWith(modId + ".")
                || remaining.startsWith(modId + ":") || remaining.startsWith(modId + "_")) {
                return modId;
            }
        }
        return null;
    }

    /** Index only registered binding IDs, once per mod, rather than retaining every translation. */
    public void indexMod(Path root, String modId, Set<String> keybindIds) {
        if (Files.isDirectory(root)) {
            Path assets = root.resolve("assets");
            if (!Files.isDirectory(assets)) {
                return;
            }
            try (var namespaces = Files.newDirectoryStream(assets)) {
                for (Path namespace : namespaces) {
                    Path language = namespace.resolve("lang/en_us.json");
                    if (Files.isRegularFile(language)) {
                        try (Reader reader = Files.newBufferedReader(language, StandardCharsets.UTF_8)) {
                            indexLanguage(languageOwner(namespace.getFileName().toString(), modId), reader, keybindIds);
                        } catch (IOException | JsonParseException ignored) {
                            // A missing or malformed mod language file must not break the controls screen.
                        }
                    }
                }
            } catch (IOException ignored) {
                // Synthetic/development mods may not expose readable resources.
            }
        } else if (Files.isRegularFile(root)) {
            try (ZipFile jar = new ZipFile(root.toFile())) {
                var entries = jar.entries();
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    String[] parts = entry.getName().split("/");
                    if (parts.length == 4 && parts[0].equals("assets")
                        && parts[2].equals("lang") && parts[3].equals("en_us.json")) {
                        try (Reader reader = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                            indexLanguage(languageOwner(parts[1], modId), reader, keybindIds);
                        } catch (IOException | JsonParseException ignored) {
                            // Continue indexing the other namespaces in this mod.
                        }
                    }
                }
            } catch (IOException ignored) {
                // Ignore unavailable mod archives.
            }
        }
    }

    private String languageOwner(String namespace, String modId) {
        // Mods sometimes put their own keybind translations in assets/minecraft.
        return !namespace.equals("minecraft") && modNames.containsKey(namespace) ? namespace : modId;
    }

    public void indexLanguage(String modId, Reader reader, Set<String> keybindIds) {
        var json = JsonParser.parseReader(reader);
        if (!json.isJsonObject()) {
            return;
        }
        for (String key : json.getAsJsonObject().keySet()) {
            if (keybindIds.contains(key)) {
                translationOwners.putIfAbsent(key, modId);
            }
        }
    }
}
