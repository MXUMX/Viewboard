package com.mx.viewboard.client.keybind;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReloadableConfigFileTest {
    @TempDir Path directory;
    private Path path() { return directory.resolve("viewboard-client.json"); }

    @Test void appliesOnlyStableEditsAndLeavesTheirFormattingAlone() throws Exception {
        var file = new ReloadableConfigFile(path());
        assertFalse(file.load().compactTooltips());
        String edit = "{\"compactTooltips\":true}";
        Files.writeString(path(), edit);
        assertTrue(file.poll(0).isEmpty());
        assertTrue(file.poll(100_000_000).isEmpty());
        assertTrue(file.poll(500_000_000).orElseThrow().compactTooltips());
        assertEquals(edit, Files.readString(path()));
        assertTrue(file.poll(1_000_000_000).isEmpty());
    }

    @Test void incompleteAndInvalidEditsDoNotReplaceSettingsOrGetOverwritten() throws Exception {
        var file = new ReloadableConfigFile(path());
        var active = file.load();
        for (String invalid : new String[] {"{", "", "null", "{\"groups\":null}", "{\"simpleMode\":\"true\"}"}) {
            Files.writeString(path(), invalid);
            assertTrue(file.poll(System.nanoTime()).isEmpty());
            assertFalse(file.save(active));
            assertEquals(invalid, Files.readString(path()));
        }
        Files.writeString(path(), "{\"compactTooltips\":true}");
        assertTrue(file.poll(Long.MAX_VALUE / 4).isEmpty());
        assertTrue(file.poll(Long.MAX_VALUE / 4 + 500_000_000).orElseThrow().compactTooltips());
    }

    @Test void repeatedlyInvalidContentIsIgnoredUntilCorrected() throws Exception {
        var file = new ReloadableConfigFile(path());
        file.load();
        Files.writeString(path(), "{\"groups\":[null]}");
        for (long now = 0; now <= 2_000_000_000L; now += 500_000_000L) assertTrue(file.poll(now).isEmpty());
        Files.writeString(path(), "{\"simpleMode\":true}");
        assertTrue(file.poll(2_500_000_000L).isEmpty());
        assertFalse(file.poll(3_000_000_000L).orElseThrow().groupsEnabled());
    }

    @Test void aPendingValidEditWinsOverAnInGameSave() throws Exception {
        var file = new ReloadableConfigFile(path());
        var old = file.load();
        String edit = "{\"showControlsRowButtons\":false}";
        Files.writeString(path(), edit);
        old.setSelectedLayout(KeyboardLayoutId.AZERTY);
        assertFalse(file.save(old));
        assertEquals(edit, Files.readString(path()));
        file.poll(0);
        assertFalse(file.poll(500_000_000).orElseThrow().controlsRowButtonsVisible());
    }

    @Test void ownAtomicSavesDoNotCauseReloadLoopsOrLeaveTemporaryFiles() throws Exception {
        var file = new ReloadableConfigFile(path());
        var active = file.load();
        active.setSelectedLayout(KeyboardLayoutId.AZERTY);
        assertTrue(file.save(active));
        assertTrue(file.poll(0).isEmpty());
        assertTrue(file.poll(500_000_000).isEmpty());
        assertEquals(KeyboardLayoutId.AZERTY, ViewBoardConfigCodec.fromLiveJson(Files.readString(path())).selectedLayout());
        try (var files = Files.list(directory)) { assertEquals(1, files.count()); }
    }

    @Test void catchesAtomicReplacementAndSameSizeSameTimestampEdits() throws Exception {
        var file = new ReloadableConfigFile(path());
        file.load();
        Files.writeString(path(), "{\"selectedLayout\":\"AZERTY\"}");
        file.poll(0); file.poll(500_000_000);
        var modified = Files.getLastModifiedTime(path());
        Path replacement = directory.resolve("editor.tmp");
        Files.writeString(replacement, "{\"selectedLayout\":\"QWERTZ\"}");
        Files.setLastModifiedTime(replacement, modified);
        Files.move(replacement, path(), StandardCopyOption.REPLACE_EXISTING);
        assertTrue(file.poll(1_000_000_000).isEmpty());
        assertEquals(KeyboardLayoutId.QWERTZ, file.poll(1_500_000_000).orElseThrow().selectedLayout());
    }

    @Test void waitsForTheLastOfSeveralRapidSaves() throws Exception {
        var file = new ReloadableConfigFile(path()); file.load();
        Files.writeString(path(), "{\"selectedLayout\":\"AZERTY\"}"); file.poll(0);
        Files.writeString(path(), "{\"selectedLayout\":\"QWERTZ\"}");
        assertTrue(file.poll(500_000_000).isEmpty());
        assertEquals(KeyboardLayoutId.QWERTZ, file.poll(1_000_000_000).orElseThrow().selectedLayout());
    }

    @Test void aDeletedFileDoesNotResetSettingsAndCanBeRecreated() throws Exception {
        var file = new ReloadableConfigFile(path()); var active = file.load();
        Files.delete(path());
        assertTrue(file.poll(0).isEmpty());
        assertFalse(file.save(active));
        assertFalse(Files.exists(path()));
        Files.writeString(path(), "{\"simpleMode\":true}"); file.poll(500_000_000);
        assertFalse(file.poll(1_000_000_000).orElseThrow().rulesEnabled());
    }

    @Test void invalidStartupFilesArePreservedAndCanRecover() throws Exception {
        Files.writeString(path(), "{unfinished");
        var file = new ReloadableConfigFile(path());
        assertThrows(com.google.gson.JsonParseException.class, file::load);
        assertFalse(file.save(new ViewBoardClientConfig()));
        assertEquals("{unfinished", Files.readString(path()));
        Files.writeString(path(), "{\"compactTooltips\":true}"); file.poll(0);
        assertTrue(file.poll(500_000_000).orElseThrow().compactTooltips());
    }
}
