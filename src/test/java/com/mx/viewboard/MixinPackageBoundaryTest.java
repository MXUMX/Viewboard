package com.mx.viewboard;

import com.google.gson.JsonParser;
import com.mx.viewboard.client.keybind.KeyConflictAnalyzer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MixinPackageBoundaryTest {
    @Test
    void reservedMixinPackagesContainOnlyConfiguredMixinsAndTheirInnerClasses() throws Exception {
        Path classes = Path.of(KeyConflictAnalyzer.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path resources = Path.of(Objects.requireNonNull(getClass().getClassLoader()
            .getResource("viewboard.mixins.json")).toURI()).getParent();
        List<String> misplaced = new ArrayList<>();
        try (var configs = Files.newDirectoryStream(resources, "*mixins.json")) {
            for (Path config : configs) {
                var json = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                String packageName = json.get("package").getAsString();
                String prefix = packageName.replace('.', '/') + "/";
                Set<String> mixins = new HashSet<>();
                for (String section : List.of("mixins", "client", "server")) {
                    if (json.has(section)) {
                        json.getAsJsonArray(section).forEach(entry -> mixins.add(entry.getAsString().replace('.', '/')));
                    }
                }
                Path directory = classes.resolve(packageName.replace('.', '/'));
                if (!Files.isDirectory(directory)) {
                    continue;
                }
                try (var files = Files.walk(directory)) {
                    for (Path file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                        String name = classes.relativize(file).toString().replace('\\', '/');
                        String relative = name.substring(prefix.length(), name.length() - ".class".length());
                        String outer = relative.split("\\$", 2)[0];
                        if (!mixins.contains(outer)) {
                            misplaced.add(name + " is reserved by " + config.getFileName());
                        }
                    }
                }
            }
        }
        assertTrue(misplaced.isEmpty(), "Ordinary classes cannot be loaded from Mixin packages: " + misplaced);
    }
}
