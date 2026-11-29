package com.mx.viewboard.client.keybind;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;

/** Content-based polling also catches same-size edits and editor atomic replacements. */
public final class ReloadableConfigFile {
    private static final long POLL_NANOS = 500_000_000L;
    private final Path path;
    private String accepted;
    private String pending;
    private String rejected;
    private long lastPoll;
    private boolean polled;

    public ReloadableConfigFile(Path path) { this.path = path; }

    public ViewBoardClientConfig load() throws IOException {
        String raw = read();
        ViewBoardClientConfig config = raw == null || raw.trim().equals("null")
            ? new ViewBoardClientConfig() : ViewBoardConfigCodec.fromLiveJson(raw);
        this.accepted = raw;
        this.save(config);
        return config;
    }

    public Optional<ViewBoardClientConfig> poll(long now) {
        if (this.polled && now - this.lastPoll < POLL_NANOS) return Optional.empty();
        this.polled = true;
        this.lastPoll = now;
        try {
            String raw = read();
            if (raw == null || Objects.equals(raw, this.accepted)) {
                this.pending = null;
                this.rejected = null;
                return Optional.empty();
            }
            if (!Objects.equals(raw, this.pending)) {
                this.pending = raw;
                this.rejected = null;
                return Optional.empty();
            }
            if (Objects.equals(raw, this.rejected)) return Optional.empty();
            try {
                ViewBoardClientConfig config = ViewBoardConfigCodec.fromLiveJson(raw);
                this.accepted = raw;
                this.pending = null;
                return Optional.of(config);
            } catch (com.google.gson.JsonParseException | IllegalArgumentException exception) {
                this.rejected = raw;
            }
        } catch (IOException exception) {
            // An editor can briefly remove/lock the file. Keep the last good configuration.
            this.pending = null;
        }
        return Optional.empty();
    }

    /** Never overwrite an external edit that has not yet been accepted by the game. */
    public boolean save(ViewBoardClientConfig config) throws IOException {
        if (!Objects.equals(read(), this.accepted)) return false;
        String json = ViewBoardConfigCodec.toJson(config);
        if (Objects.equals(json, this.accepted)) return true;
        Path directory = this.path.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, ".viewboard-", ".tmp");
        try {
            Files.writeString(temporary, json, StandardCharsets.UTF_8);
            if (!Objects.equals(read(), this.accepted)) return false;
            try {
                Files.move(temporary, this.path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, this.path, StandardCopyOption.REPLACE_EXISTING);
            }
            this.accepted = json;
            this.pending = null;
            this.rejected = null;
            return true;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private String read() throws IOException {
        try { return Files.readString(this.path, StandardCharsets.UTF_8); }
        catch (NoSuchFileException exception) { return null; }
    }
}
