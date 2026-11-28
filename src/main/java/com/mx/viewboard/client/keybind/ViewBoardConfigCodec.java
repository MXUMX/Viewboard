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
        output.addProperty("_help", "Edit while Minecraft is closed; restart to apply.");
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
}
