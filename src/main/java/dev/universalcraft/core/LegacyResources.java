package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The assets of mods from before the flattening, rewritten to what current versions read: {@code .lang} files, the
 * {@code textures/blocks} and {@code textures/items} folders, the game's own textures under their old names, and
 * vanilla-format blockstates. Recipes are not handled: results and ingredients with metadata need the code's side.
 * Not yet part of a conversion, since 1.12.2 code is not translated yet.
 */
final class LegacyResources {
    private static final Pattern LANG = Pattern.compile("assets/([^/]+)/lang/([^/]+)\\.lang");
    private static final Pattern BLOCKSTATE = Pattern.compile("assets/[^/]+/blockstates/.+\\.json");
    private static final Pattern MODEL = Pattern.compile("assets/[^/]+/models/.+\\.json");
    private static final Pattern TEXTURE = Pattern.compile("(assets/[^/]+/textures/)(block|item)s/(.+)");

    /** What could not be translated, by file. */
    final Set<String> problems = new TreeSet<>();
    private final Predicate<String> vanillaTexture;

    /** @param vanillaTexture whether the target has a texture, given as {@code block/name} or {@code item/name} */
    LegacyResources(Predicate<String> vanillaTexture) {
        this.vanillaTexture = vanillaTexture;
    }

    Map<String, byte[]> convert(Map<String, byte[]> files) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        files.forEach((name, data) -> {
            Matcher m;
            if ((m = LANG.matcher(name)).matches()) {
                out.put("assets/" + m.group(1) + "/lang/" + m.group(2).toLowerCase(Locale.ROOT) + ".json", Converter.bytes(lang(data)));
            } else if ((m = TEXTURE.matcher(name)).matches()) {
                out.put(m.group(1) + m.group(2) + "/" + m.group(3), data);
            } else if (BLOCKSTATE.matcher(name).matches() || MODEL.matcher(name).matches()) {
                try {
                    JsonObject json = Converter.json(data);
                    if (BLOCKSTATE.matcher(name).matches()) blockstate(name, json);
                    else model(name, json);
                    out.put(name, Converter.bytes(json));
                } catch (RuntimeException bad) { // malformed in any way
                    problems.add(name + ": cannot be read");
                    out.put(name, data);
                }
            } else {
                out.put(name, data);
            }
        });
        return out;
    }

    /** The keys stay as they are ({@code tile.x.name}): the old classes ask for them by these names. */
    static JsonObject lang(byte[] data) {
        JsonObject out = new JsonObject();
        for (String line : new String(data, StandardCharsets.UTF_8).replace("\uFEFF", "").split("\r?\n")) {
            int eq = line.indexOf('=');
            if (line.startsWith("#") || eq < 1) continue;
            out.addProperty(line.substring(0, eq), line.substring(eq + 1));
        }
        return out;
    }

    private void blockstate(String file, JsonObject json) {
        if (json.has("forge_marker")) {
            problems.add(file + ": Forge's blockstate format (forge_marker)");
            return;
        }
        if (json.has("variants")) {
            JsonObject out = new JsonObject();
            for (var e : json.getAsJsonObject("variants").entrySet()) {
                each(e.getValue(), this::variant);
                out.add(e.getKey().equals("normal") ? "" : e.getKey(), e.getValue());
            }
            json.add("variants", out);
        }
        if (json.has("multipart")) {
            for (JsonElement part : json.getAsJsonArray("multipart")) each(part.getAsJsonObject().get("apply"), this::variant);
        }
    }

    private static void each(JsonElement oneOrList, java.util.function.Consumer<JsonObject> sink) {
        if (oneOrList.isJsonArray()) oneOrList.getAsJsonArray().forEach(e -> sink.accept(e.getAsJsonObject()));
        else sink.accept(oneOrList.getAsJsonObject());
    }

    /** A blockstate named its models relative to {@code models/block}; now the path is given in full. */
    private void variant(JsonObject v) {
        String model = v.get("model").getAsString();
        int colon = model.indexOf(':');
        v.addProperty("model", model.substring(0, colon + 1) + "block/" + model.substring(colon + 1));
    }

    private void model(String file, JsonObject json) {
        if (!json.has("textures")) return;
        JsonObject textures = json.getAsJsonObject("textures");
        for (String key : Set.copyOf(textures.keySet())) textures.addProperty(key, texture(file, textures.get(key).getAsString()));
    }

    String texture(String file, String ref) {
        if (ref.startsWith("#")) return ref;
        int colon = ref.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : ref.substring(0, colon), path = ref.substring(colon + 1);
        Matcher m = Pattern.compile("(block|item)s/(.+)").matcher(path);
        if (!m.matches()) return ref;
        String folder = m.group(1), name = m.group(2);
        if (!namespace.equals("minecraft")) return namespace + ":" + folder + "/" + name;
        String renamed = flattened(name);
        if (!vanillaTexture.test(folder + "/" + renamed)) problems.add(file + ": the game no longer has the texture " + ref);
        return "minecraft:" + folder + "/" + renamed;
    }

    private static final Map<String, String> RENAMED = Map.ofEntries(
            Map.entry("stonebrick", "stone_bricks"), Map.entry("brick", "bricks"), Map.entry("nether_brick", "nether_bricks"),
            Map.entry("quartz_block_lines_top", "quartz_pillar_top"), Map.entry("quartz_block_lines", "quartz_pillar"),
            Map.entry("furnace_front_off", "furnace_front"), Map.entry("hardened_clay", "terracotta"),
            Map.entry("stone_slab_top", "smooth_stone"), Map.entry("stone_slab_side", "smooth_stone_slab_side"),
            Map.entry("noteblock", "note_block"), Map.entry("trapdoor", "oak_trapdoor"), Map.entry("web", "cobweb"),
            Map.entry("grass_top", "grass_block_top"), Map.entry("grass_side", "grass_block_side"),
            Map.entry("door_wood_upper", "oak_door_top"), Map.entry("door_wood_lower", "oak_door_bottom"),
            Map.entry("door_iron_upper", "iron_door_top"), Map.entry("door_iron_lower", "iron_door_bottom"));

    /** The game's own textures that 1.13 renamed, the ones mod models commonly borrow. */
    static String flattened(String name) {
        String colour = name.replace("silver", "light_gray");
        String wood = name.replace("big_oak", "dark_oak");
        Matcher m;
        if ((m = Pattern.compile("wool_colored_(.+)").matcher(colour)).matches()) return m.group(1) + "_wool";
        if ((m = Pattern.compile("hardened_clay_stained_(.+)").matcher(colour)).matches()) return m.group(1) + "_terracotta";
        if ((m = Pattern.compile("concrete_powder_(.+)").matcher(colour)).matches()) return m.group(1) + "_concrete_powder";
        if ((m = Pattern.compile("concrete_(.+)").matcher(colour)).matches()) return m.group(1) + "_concrete";
        if ((m = Pattern.compile("glass_(?!pane)(.+)").matcher(colour)).matches()) return m.group(1) + "_stained_glass";
        if ((m = Pattern.compile("planks_(.+)").matcher(wood)).matches()) return m.group(1) + "_planks";
        if ((m = Pattern.compile("log_(.+?)(_top)?").matcher(wood)).matches()) return m.group(1) + "_log" + (m.group(2) == null ? "" : "_top");
        return RENAMED.getOrDefault(name, name);
    }
}
