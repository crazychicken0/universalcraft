package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Paintings are data since 1.21, and older mods registered them in code. A mod that lists a painting in a tag and has
 * its picture gets the data file: the picture's name, and a block of the wall for each 16 pixels.
 */
final class PaintingData {
    private static final Pattern PICTURE = Pattern.compile("assets/([^/]+)/textures/painting/([^/]+)\\.png");
    private static final Pattern TAG = Pattern.compile("data/[^/]+/tags/painting_variant/.+\\.json");

    private PaintingData() { }

    static void convert(Map<String, byte[]> files, Report report) {
        StringBuilder tagged = new StringBuilder();
        files.forEach((name, data) -> {
            if (!TAG.matcher(name).matches()) return;
            JsonElement values = Converter.json(data).get("values");
            if (values != null) tagged.append(values);
        });
        if (tagged.isEmpty()) return;
        Map<String, byte[]> made = new LinkedHashMap<>();
        files.forEach((name, data) -> {
            Matcher m = PICTURE.matcher(name);
            if (!m.matches() || data.length < 24) return;
            String id = m.group(1) + ":" + m.group(2), path = "data/" + m.group(1) + "/painting_variant/" + m.group(2) + ".json";
            if (files.containsKey(path) || tagged.indexOf("\"" + id + "\"") < 0) return;
            ByteBuffer size = ByteBuffer.wrap(data, 16, 8);
            JsonObject variant = new JsonObject();
            variant.addProperty("asset_id", id);
            variant.addProperty("width", Math.max(1, Math.min(16, size.getInt() / 16)));
            variant.addProperty("height", Math.max(1, Math.min(16, size.getInt() / 16)));
            made.put(path, Converter.bytes(variant));
        });
        files.putAll(made);
        if (!made.isEmpty()) report.warnings.add("made the data of " + made.size() + " paintings from their pictures");
    }
}