package com.mx.viewboard.client.keybind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

public final class ViewBoardConfigCodec {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[][] SETTINGS = {
        {"simpleMode", "Keep Keyboard View; disable other features by default."},
        {"compactTooltips", "true: comma lists; false: separate binding lines."},
        {"showControlsRowButtons", "Show Group/Ignore buttons beside bindings and section titles."},
        {"selectedLayout", "QWERTY, AZERTY, or QWERTZ."},
        {"controlsListWidthMode", "DEFAULT, LARGE, or VERY_LARGE."}
    };
    private static final String[][] FEATURES = {
        {"ignoreFeature", "Enable conflict ignoring and its controls."},
        {"keybindGroupsFeature", "Enable groups that share a trigger."},
        {"controlsListWidthFeature", "Enable the keybind-list width selector."}
    };

    private ViewBoardConfigCodec() {
    }

    public static String toJson(ViewBoardClientConfig config) {
        JsonObject values = GSON.toJsonTree(config == null ? new ViewBoardClientConfig() : config).getAsJsonObject();
        JsonObject output = new JsonObject();
        output.addProperty("_help", "Valid file edits apply automatically within about one second.");
        for (String[] setting : SETTINGS) {
            output.addProperty("_" + setting[0], setting[1]);
            output.add(setting[0], values.remove(setting[0]));
        }

        JsonObject features = new JsonObject();
        features.addProperty("_help", "default: follow Simple Mode; enabled/disabled: force on/off.");
        for (String[] feature : FEATURES) {
            features.addProperty("_" + feature[0], feature[1]);
            features.add(feature[0], values.remove(feature[0]));
        }
        // Preserve all saved rules and groups; feature settings form the final section.
        for (var entry : values.entrySet()) output.add(entry.getKey(), entry.getValue());
        output.add("features", features);
        return GSON.toJson(output);
    }

    public static ViewBoardClientConfig fromJson(String rawJson) {
        JsonElement document = JsonParser.parseString(rawJson);
        if (document.isJsonNull()) return new ViewBoardClientConfig();
        if (!document.isJsonObject()) throw new JsonParseException("Config must be a JSON object");
        JsonObject values = document.getAsJsonObject().deepCopy();
        JsonElement features = values.get("features");
        if (features != null && features.isJsonObject()) {
            for (String[] feature : FEATURES) {
                if (features.getAsJsonObject().has(feature[0])) {
                    values.add(feature[0], features.getAsJsonObject().get(feature[0]));
                }
            }
        }
        // Older flat configs remain readable; nested choices take precedence when both exist.
        ViewBoardClientConfig config = GSON.fromJson(values, ViewBoardClientConfig.class);
        return config != null ? config : new ViewBoardClientConfig();
    }
    /** Strict parsing for disk edits; never coerce malformed setting types into live state. */
    public static ViewBoardClientConfig fromLiveJson(String rawJson) {
        JsonElement document;
        try (var reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(rawJson))) {
            reader.setLenient(false);
            document = GSON.getAdapter(JsonElement.class).read(reader);
            if (reader.peek() != com.google.gson.stream.JsonToken.END_DOCUMENT)
                throw new JsonParseException("Unexpected content after the config");
        } catch (java.io.IOException | IllegalStateException exception) {
            throw new JsonParseException("Invalid config JSON", exception);
        }
        if (document == null || !document.isJsonObject()) throw new JsonParseException("Config must be a JSON object");
        JsonObject values = document.getAsJsonObject();
        for (String field : new String[] {"simpleMode", "compactTooltips", "showControlsRowButtons"})
            primitive(values, field, false, false);
        for (String field : new String[] {"selectedLayout", "controlsListWidthMode"}) primitive(values, field, true, false);
        for (String[] feature : FEATURES) primitive(values, feature[0], true, true);
        if (values.has("features") && !values.get("features").isJsonNull()) {
            if (!values.get("features").isJsonObject()) throw new JsonParseException("features must be an object");
            for (String[] feature : FEATURES) primitive(values.getAsJsonObject("features"), feature[0], true, true);
        }
        for (String field : new String[] {"ignoredBindings", "ignoredCategories", "activeBindings"}) {
            for (JsonElement entry : array(values, field)) {
                if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString())
                    throw new JsonParseException(field + " must contain strings");
            }
        }
        var ids = new java.util.HashSet<String>();
        var members = new java.util.HashSet<String>();
        for (JsonElement element : array(values, "groups")) {
            if (!element.isJsonObject()) throw new JsonParseException("groups must contain objects");
            JsonObject group = element.getAsJsonObject();
            String id = requiredString(group, "id");
            if (!ids.add(id)) throw new JsonParseException("Duplicate group: " + id);
            requiredString(group, "name");
            bindingKey(requiredString(group, "triggerKey"));
            primitive(group, "triggerModifier", true, true);
            for (JsonElement item : array(group, "members")) {
                if (!item.isJsonObject()) throw new JsonParseException("members must contain objects");
                JsonObject member = item.getAsJsonObject();
                String binding = requiredString(member, "keybindId");
                if (!members.add(binding)) throw new JsonParseException("Binding belongs to multiple groups: " + binding);
                bindingKey(requiredString(member, "originalKey"));
                primitive(member, "originalModifier", true, true);
                primitive(member, "suspended", false, false);
            }
        }
        return fromJson(GSON.toJson(document));
    }

    private static void primitive(JsonObject object, String field, boolean string, boolean nullable) {
        if (!object.has(field)) return;
        JsonElement value = object.get(field);
        if (nullable && value.isJsonNull()) return;
        if (!value.isJsonPrimitive() || (string ? !value.getAsJsonPrimitive().isString() : !value.getAsJsonPrimitive().isBoolean()))
            throw new JsonParseException("Invalid setting type: " + field);
    }

    private static com.google.gson.JsonArray array(JsonObject object, String field) {
        if (!object.has(field)) return new com.google.gson.JsonArray();
        if (!object.get(field).isJsonArray()) throw new JsonParseException(field + " must be an array");
        return object.getAsJsonArray(field);
    }

    private static String requiredString(JsonObject object, String field) {
        primitive(object, field, true, false);
        if (!object.has(field) || object.get(field).getAsString().isBlank()) throw new JsonParseException("Missing " + field);
        return object.get(field).getAsString();
    }

    private static void bindingKey(String key) {
        String value = key.trim();
        if (value.matches("key\\.[a-z0-9_.-]+")) return;
        if (value.matches("(?i)(KEYSYM|SCANCODE|MOUSE|KEYBOARD)\\s*:\\s*-?\\d+")) {
            try { Integer.parseInt(value.substring(value.indexOf(':') + 1).trim()); return; }
            catch (NumberFormatException exception) { throw new JsonParseException("Key code out of range", exception); }
        }
        throw new JsonParseException("Invalid binding key: " + key);
    }
}
