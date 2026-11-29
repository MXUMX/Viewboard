package com.mx.viewboard.client.keybind;

import com.google.gson.JsonParseException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LiveConfigValidationTest {
    @Test void rejectsIncompleteOrLenientJsonAndTrailingDocuments() {
        for (String json : new String[] {"", "null", "[]", "{", "{'compactTooltips':true}",
            "{compactTooltips:true}", "{\"compactTooltips\":true,}", "{} {}", "{/*comment*/}"})
            assertThrows(JsonParseException.class, () -> ViewBoardConfigCodec.fromLiveJson(json), json);
    }

    @Test void rejectsMalformedSettingsAndCollectionsInsteadOfCoercingThem() {
        for (String json : new String[] {"{\"simpleMode\":\"true\"}", "{\"compactTooltips\":1}",
            "{\"selectedLayout\":null}", "{\"features\":[]}", "{\"features\":{\"ignoreFeature\":true}}",
            "{\"ignoredBindings\":null}", "{\"ignoredCategories\":[null]}", "{\"activeBindings\":[17]}",
            "{\"groups\":null}", "{\"groups\":[null]}", "{\"groups\":[{}]}"})
            assertThrows(JsonParseException.class, () -> ViewBoardConfigCodec.fromLiveJson(json), json);
    }

    @Test void validatesGroupIdentityAndMembershipBeforeChangingAnyBinding() {
        String member = "{\"keybindId\":\"key.jump\",\"originalKey\":\"KEYSYM:32\",\"originalModifier\":\"NONE\"}";
        String group = "{\"id\":\"a\",\"name\":\"Alpha\",\"triggerKey\":\"KEYSYM:65\",\"members\":[" + member + "]}";
        assertEquals(1, ViewBoardConfigCodec.fromLiveJson("{\"groups\":[" + group + "]}").groups().size());
        for (String invalid : new String[] {group + "," + group,
            group + "," + group.replace("\"id\":\"a\"", "\"id\":\"b\""),
            group.replace("KEYSYM:32", "not-a-key"), group.replace("KEYSYM:32", "KEYBOARD:32"),
            group.replace("KEYSYM:32", "key.keyboard.a"), group.replace("KEYSYM:32", "KEYSYM:99999999999999"),
            group.replace("[" + member + "]", "null")})
            assertThrows(JsonParseException.class, () -> ViewBoardConfigCodec.fromLiveJson("{\"groups\":[" + invalid + "]}"));
    }

    @Test void acceptsSavedAndLegacyConfigsAndDocumentedFeatureFallbacks() {
        var generated = ViewBoardConfigCodec.fromLiveJson(ViewBoardConfigCodec.toJson(new ViewBoardClientConfig()));
        assertTrue(generated.groupsEnabled());
        var legacy = ViewBoardConfigCodec.fromLiveJson("{\"simpleMode\":true,\"ignoreFeature\":\"enabled\"}");
        assertTrue(legacy.ignoreEnabled()); assertFalse(legacy.groupsEnabled());
        var nested = ViewBoardConfigCodec.fromLiveJson("{\"simpleMode\":true,\"features\":{\"ignoreFeature\":\"enabled\",\"keybindGroupsFeature\":null}}");
        assertTrue(nested.ignoreEnabled()); assertFalse(nested.groupsEnabled());
    }
}
