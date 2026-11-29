package com.mx.viewboard.client.keybind;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.client.Minecraft;

public final class ViewBoardConfigStore {
    private static final String FILE_NAME = "viewboard-client.json";
    private static ReloadableConfigFile file;
    private static Path filePath;
    private ViewBoardConfigStore() {}

    private static ReloadableConfigFile file() {
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(FILE_NAME);
        if (!path.equals(filePath)) {
            filePath = path;
            file = new ReloadableConfigFile(path);
        }
        return file;
    }

    public static ViewBoardClientConfig load() {
        try { return file().load(); }
        catch (IOException | JsonParseException exception) { return new ViewBoardClientConfig(); }
    }

    public static Optional<ViewBoardClientConfig> poll() { return file().poll(System.nanoTime()); }

    public static void save(ViewBoardClientConfig config) {
        try { file().save(config); }
        catch (IOException exception) {
            System.getLogger(ViewBoardConfigStore.class.getName()).log(System.Logger.Level.WARNING,
                "Could not save ViewBoard config; keeping the current settings", exception);
        }
    }

    public static String toJson(ViewBoardClientConfig config) { return ViewBoardConfigCodec.toJson(config); }
    public static ViewBoardClientConfig fromJson(String rawJson) { return ViewBoardConfigCodec.fromJson(rawJson); }
}
