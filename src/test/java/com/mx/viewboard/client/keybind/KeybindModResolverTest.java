package com.mx.viewboard.client.keybind;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeybindModResolverTest {
    @TempDir
    Path temporaryDirectory;

    private KeybindModResolver resolver() {
        return new KeybindModResolver(Map.of(
            "minecraft", "Minecraft", "create", "Create", "create_extra", "Create Extra",
            "immersive_aircraft", "Immersive Aircraft"
        ));
    }

    @Test
    void resolvesNamespaceConventionsAndPrefersTheBindingOverItsCategory() {
        var resolver = resolver();
        for (String id : Set.of("key.create.ponder", "create.keyinfo.ponder", "create:ponder", "key.create_ponder")) {
            assertEquals("Create", resolver.resolve(id, "key.categories.immersive_aircraft").orElseThrow());
        }
        assertEquals("Immersive Aircraft", resolver.resolve("key.immersive_aircraft.pitch_up", "key.categories.movement").orElseThrow());
        assertEquals("Create Extra", resolver.resolve("key.create_extra.action", "").orElseThrow());
    }

    @Test
    void fallsBackToCategoryAndDoesNotMatchAnUnrelatedSubstring() {
        var resolver = resolver();
        assertEquals("Create", resolver.resolve("legacy.ponder", "key.categories.create").orElseThrow());
        assertEquals("Create", resolver.resolve("legacy.ponder", "Create").orElseThrow());
        assertTrue(resolver.resolve("key.recreate.ponder", "key.categories.movement").isEmpty());
        assertTrue(resolver.resolve("key.missing.action", "key.categories.movement").isEmpty());
    }

    @Test
    void translationOwnershipPrecedesCategoryAndOnlyIndexesRegisteredBindings() {
        var resolver = resolver();
        resolver.indexLanguage("create", new StringReader("{\"legacy.ponder\":\"Ponder\",\"block.create.gear\":\"Gear\"}"), Set.of("legacy.ponder"));
        resolver.indexLanguage("minecraft", new StringReader("{\"key.forward\":\"Walk Forwards\"}"), Set.of("key.forward"));
        assertEquals("Create", resolver.resolve("legacy.ponder", "key.categories.immersive_aircraft").orElseThrow());
        assertEquals("Minecraft", resolver.resolve("key.forward", "key.categories.create").orElseThrow());
        assertTrue(resolver.resolve("block.create.gear", "").isEmpty());
    }

    @Test
    void languageOwnershipOverridesCoincidentallyMatchingModIds() {
        var resolver = new KeybindModResolver(Map.of("minecraft", "Minecraft", "forward", "Forward Mod"));
        resolver.indexLanguage("minecraft", new StringReader("{\"key.forward\":\"Walk Forwards\"}"), Set.of("key.forward"));
        assertEquals("Minecraft", resolver.resolve("key.forward", "key.categories.movement").orElseThrow());
    }

    @Test
    void readsDevelopmentResourcesIncludingNonstandardNamespaces() throws IOException {
        var resolver = resolver();
        Path language = temporaryDirectory.resolve("assets/legacy_namespace/lang/en_us.json");
        Files.createDirectories(language.getParent());
        Files.writeString(language, "{\"legacy.ponder\":\"Ponder\"}");
        resolver.indexMod(temporaryDirectory, "create", Set.of("legacy.ponder"));
        assertEquals("Create", resolver.resolve("legacy.ponder", "").orElseThrow());
    }

    @Test
    void readsModJarsAndUsesAssetNamespaceForMultimodJars() throws IOException {
        Path jar = temporaryDirectory.resolve("mods.jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("assets/immersive_aircraft/lang/en_us.json"));
            zip.write("{\"legacy.pitch_up\":\"Plane Pitch Up\"}".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("assets/minecraft/lang/en_us.json"));
            zip.write("{\"legacy.ponder\":\"Ponder\"}".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        var resolver = resolver();
        resolver.indexMod(jar, "create", Set.of("legacy.pitch_up", "legacy.ponder"));
        assertEquals("Immersive Aircraft", resolver.resolve("legacy.pitch_up", "").orElseThrow());
        assertEquals("Create", resolver.resolve("legacy.ponder", "").orElseThrow());
    }

    @Test
    void attributesTheBundledPonderShortcutToCreateWhenInstalled() {
        var resolver = new KeybindModResolver(Map.of("create", "Create", "ponder", "Ponder"));
        resolver.indexLanguage("ponder", new StringReader("{\"key.ponder.ponder\":\"Ponder\"}"), Set.of("key.ponder.ponder"));
        assertEquals("Create", resolver.resolve("key.ponder.ponder", "key.categories.ponder").orElseThrow());
        assertEquals("Ponder", resolver.resolve("key.ponder.other", "key.categories.ponder").orElseThrow());
        var withoutCreate = new KeybindModResolver(Map.of("ponder", "Ponder"));
        assertEquals("Ponder", withoutCreate.resolve("key.ponder.ponder", "key.categories.ponder").orElseThrow());
    }

    @Test
    void ignoresMissingAndMalformedResources() throws IOException {
        Path language = temporaryDirectory.resolve("assets/create/lang/en_us.json");
        Files.createDirectories(language.getParent());
        Files.writeString(language, "{invalid json");
        var resolver = resolver();
        resolver.indexMod(temporaryDirectory.resolve("missing.jar"), "create", Set.of("legacy.ponder"));
        resolver.indexMod(temporaryDirectory, "create", Set.of("legacy.ponder"));
        assertTrue(resolver.resolve("legacy.ponder", "").isEmpty());
        assertEquals("Create", resolver.resolve("key.create.ponder", "").orElseThrow());
    }
}
