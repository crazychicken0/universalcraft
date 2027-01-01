package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Item definitions for old models whose geometry came from an item renderer or a perspective loader. */
final class OldItemModels {
    private static final String CHESTS = "assets/minecraft/atlases/chests.json";
    private static final Set<String> CONTEXTS = Set.of("gui", "fixed", "ground", "head", "firstperson_lefthand",
            "firstperson_righthand", "thirdperson_lefthand", "thirdperson_righthand");
    private static final Set<String> DYES = Set.of("white", "orange", "magenta", "light_blue", "yellow", "lime",
            "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    private OldItemModels() {}

    static void adapt(Map<String, byte[]> files, String path, String namespace, String id, JsonObject definition) {
        JsonObject original = read(files, path);
        if (original == null) return;
        if ("neoforge:separate_transforms".equals(string(original, "loader"))) {
            perspectives(original, definition);
            return;
        }
        String parent = string(original, "parent");
        if (original.size() == 1 && id.endsWith("_spawn_egg")
                && ("item/template_spawn_egg".equals(parent) || "minecraft:item/template_spawn_egg".equals(parent))) {
            OldEggModels.define(files, namespace, definition);
            return;
        }
        if ((namespace + ":block/" + id).equals(parent)) {
            farmland(files, "assets/" + namespace + "/models/block/" + id + ".json");
        }
        if ("item/template_skull".equals(parent) || "minecraft:item/template_skull".equals(parent)) {
            head(files, namespace, id, definition);
            return;
        }
        boolean entity = "builtin/entity".equals(parent) || "minecraft:builtin/entity".equals(parent);
        if (id.startsWith("flag_") && DYES.contains(id.substring(5))
                && (entity || (namespace + ":item/flag_black").equals(parent))
                && files.containsKey("assets/" + namespace + "/textures/entity/banner/flags/base.png")) {
            // The banner renderer reads the stack's BANNER_PATTERNS, including designs added at a loom.
            JsonObject banner = new JsonObject();
            banner.addProperty("type", "minecraft:banner");
            banner.addProperty("color", id.substring(5));
            special(definition, "minecraft:item/template_banner", banner, 2f / 3f);
            return;
        }
        if (!entity) return;
        if (id.endsWith("_chest") && chest(files, namespace, id, definition)) {
            original.addProperty("parent", "minecraft:item/template_chest");
        } else if (id.endsWith("_block") && original.has("textures") && original.get("textures").isJsonObject()
                && (namespace + ":block/" + id).equals(string(original.getAsJsonObject("textures"), "particle"))
                && files.containsKey("assets/" + namespace + "/textures/block/" + id + ".png")
                && files.containsKey("assets/" + namespace + "/textures/block/" + id + "_colors.png")
                && !files.containsKey("assets/" + namespace + "/models/block/" + id + ".json")) {
            // A procedurally tinted cube can still use its own untinted surface in the inventory.
            original.addProperty("parent", "minecraft:block/cube_all");
            original.getAsJsonObject("textures").addProperty("all", namespace + ":block/" + id);
        } else {
            // Keep the item's own display transforms and inherit the mod's empty/default geometry.
            String geometry = defaultGeometry(files, namespace, id);
            if (geometry == null) return;
            original.addProperty("parent", geometry);
        }
        files.put(path, Converter.bytes(original));
    }

    /** The replacement indented cube splits the old farmland dirt slot across two faces. */
    private static void farmland(Map<String, byte[]> files, String path) {
        JsonObject block = read(files, path);
        if (block == null || !block.has("textures") || !block.get("textures").isJsonObject()) return;
        String parent = string(block, "parent");
        if (!"block/template_farmland".equals(parent) && !"minecraft:block/template_farmland".equals(parent)) return;
        JsonObject textures = block.getAsJsonObject("textures");
        if (!textures.has("dirt") || !textures.has("top")) return;
        if (!textures.has("bottom")) textures.add("bottom", textures.get("dirt"));
        if (!textures.has("side")) textures.add("side", textures.get("dirt"));
        block.addProperty("parent", "minecraft:block/template_cube_bottom_top_indented");
        files.put(path, Converter.bytes(block));
    }

    /** The 26.4 head renderer accepts a skin relative to textures/entity. Pick the skull geometry
     * with the matching skin layout, preferring a mod's head skin to the corresponding mob skin. */
    private static void head(Map<String, byte[]> files, String namespace, String id, JsonObject definition) {
        if (!id.endsWith("_head")) return;
        String mob = id.substring(0, id.length() - 5);
        String kind = switch (mob) {
            case "piglin_brute", "zombified_piglin" -> "piglin";
            case "husk", "drowned" -> "zombie";
            case "blaze", "stray", "spider", "cave_spider", "enderman" -> "skeleton";
            default -> null;
        };
        if (kind == null) return;
        String texture;
        if (files.containsKey("assets/" + namespace + "/textures/entity/" + id + ".png")) {
            texture = namespace + ":" + id;
        } else {
            String folder = switch (mob) {
                case "blaze", "enderman" -> mob;
                case "cave_spider", "spider" -> "spider";
                default -> kind;
            };
            texture = "minecraft:" + folder + "/" + mob;
        }
        JsonObject head = new JsonObject();
        head.addProperty("type", "minecraft:head");
        head.addProperty("kind", kind);
        head.addProperty("texture", texture);
        special(definition, "minecraft:item/template_skull", head, 1);
    }

    /** Native head and banner geometry uses a bottom-centred origin with the Y and Z axes reversed. */
    private static void special(JsonObject definition, String base, JsonObject renderer, float scale) {
        definition.addProperty("type", "minecraft:special");
        definition.addProperty("base", base);
        definition.add("model", renderer);
        JsonObject transform = new JsonObject();
        transform.add("translation", vector(.5f, 0, .5f));
        transform.add("left_rotation", vector(1, 0, 0, 0));
        transform.add("right_rotation", vector(0, 0, 0, 1));
        transform.add("scale", vector(scale, scale, scale));
        definition.add("transformation", transform);
    }

    private static JsonArray vector(float... values) {
        JsonArray result = new JsonArray();
        for (float value : values) result.add(value);
        return result;
    }

    private static String defaultGeometry(Map<String, byte[]> files, String namespace, String id) {
        for (String model : List.of("item/" + id + "_gui", "item/" + id + "_template", id + "/default",
                "block/" + id, "block/" + id + "_model", "block/" + id + "_frame")) {
            JsonObject candidate = read(files, "assets/" + namespace + "/models/" + model + ".json");
            if (candidate == null || candidate.has("loader")) continue;
            String parent = string(candidate, "parent");
            boolean generated = "item/generated".equals(parent) || "minecraft:item/generated".equals(parent);
            boolean elements = candidate.has("elements") && candidate.get("elements").isJsonArray()
                    && !candidate.getAsJsonArray("elements").isEmpty();
            if (generated || elements) return namespace + ":" + model;
            if ((namespace + ":" + id + "/base").equals(parent) && model.equals(id + "/default")) {
                // Some cross-mod item models still refer to model/<variant> after the variant
                // texture moved to block/<variant>. Expose that alias only for a proven source.
                String texture = namespace + ":block/" + model;
                if (candidate.has("textures") && candidate.get("textures").isJsonObject()
                        && texture.equals(string(candidate.getAsJsonObject("textures"), "all"))
                        && files.containsKey("assets/" + namespace + "/textures/block/" + model + ".png")
                        && !files.containsKey("assets/" + namespace + "/textures/model/" + model + ".png")) {
                    String path = "assets/minecraft/atlases/blocks.json";
                    JsonObject atlas = read(files, path);
                    if (atlas == null && !files.containsKey(path)) {
                        atlas = new JsonObject();
                        atlas.add("sources", new JsonArray());
                    }
                    if (atlas != null && atlas.has("sources") && atlas.get("sources").isJsonArray()) {
                        alias(files, path, atlas, texture, namespace + ":model/" + model);
                    }
                }
                return namespace + ":" + model;
            }
        }
        return null;
    }

    /** Only parent-only entries can be represented by a direct reference to a vanilla item model. */
    private static void perspectives(JsonObject original, JsonObject definition) {
        String base = modelReference(original.get("base"));
        if (base == null || !original.has("perspectives") || !original.get("perspectives").isJsonObject()) return;
        JsonArray cases = new JsonArray();
        for (var e : original.getAsJsonObject("perspectives").entrySet()) {
            String model = modelReference(e.getValue());
            if (!CONTEXTS.contains(e.getKey()) || model == null) return;
            JsonObject entry = new JsonObject();
            entry.addProperty("when", e.getKey());
            entry.add("model", cuboid(model));
            cases.add(entry);
        }
        if (cases.isEmpty()) return;
        definition.remove("model");
        definition.addProperty("type", "minecraft:select");
        definition.addProperty("property", "minecraft:display_context");
        definition.add("cases", cases);
        definition.add("fallback", cuboid(base));
    }

    private static String modelReference(JsonElement element) {
        if (element == null || !element.isJsonObject() || element.getAsJsonObject().size() != 1) return null;
        return string(element.getAsJsonObject(), "parent");
    }

    private static JsonObject cuboid(String model) {
        JsonObject result = new JsonObject();
        result.addProperty("type", "minecraft:model");
        result.addProperty("model", model);
        return result;
    }

    /** A 26.4 chest renderer looks up entity/chest/<texture> in the chest atlas. Alias the existing sprite source
     * rather than moving the texture that the block entity renderer also uses. */
    private static boolean chest(Map<String, byte[]> files, String namespace, String id, JsonObject definition) {
        JsonObject atlas = read(files, CHESTS);
        if (atlas == null || !atlas.has("sources") || !atlas.get("sources").isJsonArray()) return false;
        String variant = id.substring(0, id.length() - "_chest".length());
        boolean trapped = variant.startsWith("trapped_");
        if (trapped) variant = variant.substring("trapped_".length());
        String texture = trapped ? "trap" : "normal";
        if (variant.startsWith("lootr_")) {
            variant = variant.substring("lootr_".length());
            texture = "lootr_" + texture;
        }
        JsonArray sources = atlas.getAsJsonArray("sources");
        for (JsonElement entry : sources) {
            if (!entry.isJsonObject()) continue;
            JsonObject directory = entry.getAsJsonObject();
            String type = string(directory, "type");
            String folder = string(directory, "source");
            if (folder == null || !("directory".equals(type) || "minecraft:directory".equals(type))) continue;
            String resource = folder + "/" + variant + "/" + texture;
            if (!files.containsKey("assets/" + namespace + "/textures/" + resource + ".png")) continue;
            alias(files, CHESTS, atlas, namespace + ":" + resource, namespace + ":entity/chest/universalcraft/" + id);
            JsonObject chest = new JsonObject();
            chest.addProperty("type", "minecraft:chest");
            chest.addProperty("texture", namespace + ":universalcraft/" + id);
            definition.addProperty("type", "minecraft:special");
            definition.add("base", definition.remove("model"));
            definition.add("model", chest);
            return true;
        }
        return false;
    }

    private static void alias(Map<String, byte[]> files, String path, JsonObject atlas, String resource, String sprite) {
        JsonObject alias = new JsonObject();
        alias.addProperty("type", "minecraft:single");
        alias.addProperty("resource", resource);
        alias.addProperty("sprite", sprite);
        JsonArray sources = atlas.getAsJsonArray("sources");
        if (!sources.contains(alias)) sources.add(alias);
        files.put(path, Converter.bytes(atlas));
    }

    private static JsonObject read(Map<String, byte[]> files, String path) {
        byte[] data = files.get(path);
        if (data == null) return null;
        try {
            return Converter.json(data);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String string(JsonObject object, String name) {
        JsonElement value = object.get(name);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : null;
    }
}
