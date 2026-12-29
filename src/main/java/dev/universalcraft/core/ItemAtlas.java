package dev.universalcraft.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Item models that mix item and block textures. Since 1.21.11 those are in two atlases, and an item whose quads come from both is not
 * drawn ("Multiple atlases used in model"). Such an item gets a model of its own that takes the block textures from the item atlas, under
 * names of their own; the old model stays as it is for blocks and for the mod's code.
 */
final class ItemAtlas {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ItemAtlas() {
    }

    /** Converts the item definitions among these files in place. */
    static void convert(Map<String, byte[]> files, String source, String target) {
        if (source == null) return;
        try {
            if (Converter.compare(source, "1.21.11") >= 0 || Converter.compare(target, "1.21.11") < 0) return;
        } catch (RuntimeException e) {
            return;
        }

        Map<String, Paletted> paletted = readPaletted(files);
        List<Definition> definitions = readDefinitions(files);
        Set<String> usedPaletted = new LinkedHashSet<>();

        while (true) {
            Set<String> nowUsed = new LinkedHashSet<>(usedPaletted);
            for (Definition definition : definitions) {
                Resolution resolution = resolve(files, definition.model);
                if (resolution == null || resolution.loader) continue;
                if (!mixed(resolution, usedPaletted)) continue;
                for (TextureSlot slot : resolution.textures.values()) {
                    if (slot.texture != null && palettedSprite(slot.texture, paletted) != null) nowUsed.add(slot.texture);
                }
            }
            if (nowUsed.equals(usedPaletted)) break;
            usedPaletted.clear();
            usedPaletted.addAll(nowUsed);
        }

        Map<String, String> aliases = new LinkedHashMap<>();
        Map<String, JsonObject> wrappers = new LinkedHashMap<>();
        Set<String> rootsToWrite = new LinkedHashSet<>();
        for (Definition definition : definitions) {
            Resolution resolution = resolve(files, definition.model);
            if (resolution == null || resolution.loader) continue;
            if (!mixed(resolution, usedPaletted)) continue;

            String oldId = normalizeId(definition.model);
            int colon = oldId.indexOf(':');
            String oldNamespace = oldId.substring(0, colon);
            String oldPath = oldId.substring(colon + 1);
            String relative = oldPath.startsWith("item/") ? oldPath.substring(5) : oldPath;
            String wrapperPath = "assets/" + oldNamespace + "/models/item/universalcraft/" + relative + ".json";
            JsonObject wrapper = wrappers.computeIfAbsent(wrapperPath, k -> {
                JsonObject out = new JsonObject();
                out.addProperty("parent", oldId);
                out.add("textures", new JsonObject());
                return out;
            });
            JsonObject overrides = wrapper.getAsJsonObject("textures");

            for (Map.Entry<String, TextureSlot> entry : resolution.textures.entrySet()) {
                TextureSlot slot = entry.getValue();
                if (!slot.direct || slot.texture == null) continue;
                if (palettedSprite(slot.texture, paletted) != null || isItemTexture(slot.texture)) continue;
                String alias = aliases.computeIfAbsent(slot.texture, ItemAtlas::aliasFor);
                overrides.addProperty(entry.getKey(), alias);
            }
            if (overrides.size() > 0) {
                definition.changedModel = oldNamespace + ":item/universalcraft/" + relative;
                rootsToWrite.add(definition.path);
            }
        }

        Map<String, JsonObject> copiedSources = copySources(paletted, usedPaletted);
        if (aliases.isEmpty() && copiedSources.isEmpty()) return;
        if (!addItemsSources(files, aliases, copiedSources)) return;

        for (var wrapper : wrappers.entrySet()) {
            if (wrapper.getValue().getAsJsonObject("textures").size() > 0) {
                files.putIfAbsent(wrapper.getKey(), bytes(wrapper.getValue()));
            }
        }
        for (Definition definition : definitions) {
            if (definition.changedModel != null && rootsToWrite.contains(definition.path)) {
                definition.update();
                files.put(definition.path, bytes(definition.root));
            }
        }
    }

    private static final class TextureSlot {
        final String texture;
        final boolean direct;

        TextureSlot(String texture, boolean direct) {
            this.texture = texture;
            this.direct = direct;
        }
    }

    private static final class Resolution {
        final Map<String, TextureSlot> textures;
        final boolean loader;

        Resolution(Map<String, TextureSlot> textures, boolean loader) {
            this.textures = textures;
            this.loader = loader;
        }
    }

    private static final class Definition {
        final String path;
        final String model;
        final JsonObject root;
        final JsonObject modelObject;
        String changedModel;

        Definition(String path, String model, JsonObject root, JsonObject modelObject) {
            this.path = path;
            this.model = model;
            this.root = root;
            this.modelObject = modelObject;
        }

        void update() {
            modelObject.addProperty("model", changedModel);
        }
    }

    private static final class Paletted {
        final JsonObject source;
        final String texture;
        final String sourceTexture;
        final String separator;

        Paletted(JsonObject source, String texture, String sourceTexture, String separator) {
            this.source = source;
            this.texture = texture;
            this.sourceTexture = sourceTexture;
            this.separator = separator;
        }
    }

    private static List<Definition> readDefinitions(Map<String, byte[]> files) {
        List<Definition> out = new ArrayList<>();
        for (var entry : files.entrySet()) {
            String path = entry.getKey();
            if (!path.matches("assets/[^/]+/items/.*\\.json")) continue;
            JsonObject root = readObject(files, path);
            if (root != null) collectModels(root, root, path, out);
        }
        return out;
    }

    private static void collectModels(JsonElement element, JsonObject root, String path, List<Definition> out) {
        if (element == null) return;
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) collectModels(child, root, path, out);
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            String type = string(object, "type");
            if (type != null && (type.equals("minecraft:model") || type.equals("model"))) {
                String model = string(object, "model");
                if (model != null) out.add(new Definition(path, model, root, object));
            }
            for (var entry : object.entrySet()) collectModels(entry.getValue(), root, path, out);
        }
    }

    private static Resolution resolve(Map<String, byte[]> files, String modelId) {
        Map<String, TextureSlot> resolved = new LinkedHashMap<>();
        Set<String> visited = new LinkedHashSet<>();
        String current = normalizeId(modelId);
        boolean loader = false;

        while (current != null && visited.add(current)) {
            JsonObject model = modelObject(files, current);
            if (model == null) break;
            if (model.has("loader")) loader = true;
            JsonObject textures = model.has("textures") && model.get("textures").isJsonObject()
                    ? model.getAsJsonObject("textures") : null;
            if (textures != null) {
                for (var entry : textures.entrySet()) {
                    if (resolved.containsKey(entry.getKey())) continue;
                    String value = textureValue(entry.getValue());
                    if (value != null && !value.startsWith("#")) value = normalizeId(value);
                    resolved.put(entry.getKey(), new TextureSlot(value, value != null && !value.startsWith("#")));
                }
            }
            if (!model.has("parent") || !model.get("parent").isJsonPrimitive()) break;
            String parent = model.get("parent").getAsString();
            if (parent == null || parent.isBlank()) break;
            current = normalizeId(parent);
        }
        if (loader) return new Resolution(resolved, true);

        Map<String, TextureSlot> out = new LinkedHashMap<>();
        for (var entry : resolved.entrySet()) {
            TextureSlot slot = entry.getValue();
            String texture = slot.texture;
            boolean direct = slot.direct;
            if (texture != null && texture.startsWith("#")) {
                direct = false;
                texture = followReference(texture.substring(1), resolved, new LinkedHashSet<>());
            }
            out.put(entry.getKey(), new TextureSlot(texture, direct));
        }
        return new Resolution(out, false);
    }

    private static String followReference(String slot, Map<String, TextureSlot> slots, Set<String> visited) {
        if (!visited.add(slot) || !slots.containsKey(slot)) return null;
        TextureSlot next = slots.get(slot);
        if (next.texture == null) return null;
        if (next.texture.startsWith("#")) return followReference(next.texture.substring(1), slots, visited);
        return next.texture;
    }

    private static boolean mixed(Resolution resolution, Set<String> usedPaletted) {
        boolean hasItems = false;
        boolean hasBlocks = false;
        for (TextureSlot slot : resolution.textures.values()) {
            String texture = slot.texture;
            if (texture == null) continue;
            if (isItemTexture(texture) || usedPaletted.contains(texture)) hasItems = true;
            else hasBlocks = true;
        }
        return hasItems && hasBlocks;
    }

    private static JsonObject modelObject(Map<String, byte[]> files, String id) {
        int colon = id.indexOf(':');
        if (colon < 0) return null;
        return readObject(files, "assets/" + id.substring(0, colon) + "/models/" + id.substring(colon + 1) + ".json");
    }

    private static JsonObject readObject(Map<String, byte[]> files, String path) {
        byte[] data = files.get(path);
        if (data == null) return null;
        try {
            JsonElement parsed = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static byte[] bytes(JsonObject object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }

    private static String textureValue(JsonElement value) {
        if (value == null) return null;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) return value.getAsString();
        if (value.isJsonObject()) {
            JsonElement sprite = value.getAsJsonObject().get("sprite");
            if (sprite != null && sprite.isJsonPrimitive() && sprite.getAsJsonPrimitive().isString()) return sprite.getAsString();
        }
        return null;
    }

    private static String normalizeId(String id) {
        return id.indexOf(':') >= 0 ? id : "minecraft:" + id;
    }

    private static boolean isItemTexture(String texture) {
        String path = texture.substring(texture.indexOf(':') + 1);
        return path.startsWith("item/");
    }

    private static String aliasFor(String texture) {
        return texture.replaceFirst(":", ":item/universalcraft/");
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : null;
    }

    private static Map<String, Paletted> readPaletted(Map<String, byte[]> files) {
        Map<String, Paletted> out = new LinkedHashMap<>();
        JsonObject atlas = readObject(files, "assets/minecraft/atlases/blocks.json");
        if (atlas == null || !atlas.has("sources") || !atlas.get("sources").isJsonArray()) return out;
        for (JsonElement sourceElement : atlas.getAsJsonArray("sources")) {
            if (!sourceElement.isJsonObject()) continue;
            JsonObject source = sourceElement.getAsJsonObject();
            String type = string(source, "type");
            if (type == null || !(type.equals("minecraft:paletted_permutations") || type.equals("paletted_permutations"))) continue;
            JsonElement textures = source.get("textures");
            JsonElement permutations = source.get("permutations");
            if (textures == null || !textures.isJsonArray() || permutations == null || !permutations.isJsonObject()) continue;
            boolean permutationsValid = true;
            for (var entry : permutations.getAsJsonObject().entrySet()) {
                if (!entry.getValue().isJsonPrimitive() || !entry.getValue().getAsJsonPrimitive().isString()) {
                    permutationsValid = false;
                    break;
                }
            }
            if (!permutationsValid) continue;
            String separator = "_";
            if (source.has("separator") && source.get("separator").isJsonPrimitive()
                    && source.get("separator").getAsJsonPrimitive().isString()) {
                separator = source.get("separator").getAsString();
            }
            for (JsonElement textureElement : textures.getAsJsonArray()) {
                if (!textureElement.isJsonPrimitive() || !textureElement.getAsJsonPrimitive().isString()) continue;
                String sourceTexture = textureElement.getAsString();
                String texture = normalizeId(sourceTexture);
                out.put(texture, new Paletted(source, texture, sourceTexture, separator));
            }
        }
        return out;
    }

    private static String palettedSprite(String texture, Map<String, Paletted> paletted) {
        if (texture == null) return null;
        for (Paletted entry : paletted.values()) {
            JsonObject permutations = entry.source.getAsJsonObject("permutations");
            for (String permutation : permutations.keySet()) {
                if (texture.equals(entry.texture + entry.separator + permutation)) return entry.texture;
            }
        }
        return null;
    }

    private static Map<String, JsonObject> copySources(Map<String, Paletted> paletted, Set<String> usedSprites) {
        Map<String, JsonObject> out = new LinkedHashMap<>();
        Set<String> seenSources = new LinkedHashSet<>();
        for (Paletted entry : paletted.values()) {
            String sourceKey = entry.source.toString();
            if (!seenSources.add(sourceKey)) continue;
            Set<String> usedTextures = new LinkedHashSet<>();
            JsonObject permutations = entry.source.getAsJsonObject("permutations");
            for (Paletted candidate : paletted.values()) {
                if (!candidate.source.toString().equals(sourceKey)) continue;
                for (String permutation : permutations.keySet()) {
                    String sprite = candidate.texture + candidate.separator + permutation;
                    if (usedSprites.contains(sprite)) usedTextures.add(candidate.sourceTexture);
                }
            }
            if (usedTextures.isEmpty()) continue;
            JsonObject copy = entry.source.deepCopy();
            JsonArray textures = new JsonArray();
            for (String texture : usedTextures) textures.add(texture);
            copy.add("textures", textures);
            out.put(entry.source.toString(), copy);
        }
        return out;
    }

    private static boolean addItemsSources(Map<String, byte[]> files, Map<String, String> aliases,
                                           Map<String, JsonObject> copiedSources) {
        String path = "assets/minecraft/atlases/items.json";
        JsonObject atlas = readObject(files, path);
        if (atlas == null) {
            if (files.containsKey(path)) return false;
            atlas = new JsonObject();
        }
        if (atlas.has("sources") && !atlas.get("sources").isJsonArray()) return false;
        if (!atlas.has("sources")) atlas.add("sources", new JsonArray());
        JsonArray sources = atlas.getAsJsonArray("sources");

        boolean changed = false;
        for (var entry : aliases.entrySet()) {
            JsonObject source = new JsonObject();
            source.addProperty("type", "minecraft:single");
            source.addProperty("resource", entry.getKey());
            source.addProperty("sprite", entry.getValue());
            if (!containsJson(sources, source)) {
                sources.add(source);
                changed = true;
            }
        }
        for (JsonObject source : copiedSources.values()) {
            if (!containsJson(sources, source)) {
                sources.add(source);
                changed = true;
            }
        }
        if (changed) files.put(path, bytes(atlas));
        return true;
    }

    private static boolean containsJson(JsonArray array, JsonObject expected) {
        for (JsonElement element : array) if (element.isJsonObject() && element.getAsJsonObject().equals(expected)) return true;
        return false;
    }
}
