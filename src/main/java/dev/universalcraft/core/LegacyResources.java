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
 * Forge's blockstate format is turned into the game's.
 */
final class LegacyResources {
    private static final Pattern LANG = Pattern.compile("assets/([^/]+)/lang/([^/]+)\\.lang");
    private static final Pattern BLOCKSTATE = Pattern.compile("assets/[^/]+/blockstates/.+\\.json");
    private static final Pattern MODEL = Pattern.compile("assets/[^/]+/models/.+\\.json");
    private static final Pattern ITEM_MODEL = Pattern.compile("assets/([^/]+)/models/item/([^/]+)\\.json");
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
        Map<String, JsonObject> inventoryColours = new LinkedHashMap<>();
        files.forEach((name, data) -> {
            Matcher m;
            if ((m = LANG.matcher(name)).matches()) {
                out.put("assets/" + m.group(1) + "/lang/" + m.group(2).toLowerCase(Locale.ROOT) + ".json", Converter.bytes(lang(data)));
            } else if ((m = TEXTURE.matcher(name)).matches()) {
                out.put(m.group(1) + m.group(2) + "/" + m.group(3), data);
            } else if (BLOCKSTATE.matcher(name).matches() || MODEL.matcher(name).matches()) {
                try {
                    JsonObject json = Converter.json(data);
                    if (!BLOCKSTATE.matcher(name).matches()) model(name, json, files);
                    else if (json.has("forge_marker")) json = forge(name, json, out, inventoryColours);
                    else blockstate(name, json);
                    out.put(name, Converter.bytes(json));
                } catch (RuntimeException bad) { // malformed in any way
                    problems.add(name + ": cannot be read");
                    out.put(name, data);
                }
            } else {
                out.put(name, data);
            }
        });
        inventoryColours.forEach((path, defaults) -> {
            if (!out.containsKey(path)) return;
            try {
                JsonObject item = Converter.json(out.get(path));
                if (defaults.get("parent").equals(item.get("parent"))) {
                    out.put(path, Converter.bytes(merge(defaults, item)));
                }
            } catch (RuntimeException ignored) {
                // Malformed models have already been reported above.
            }
        });
        itemDefinitions(out);
        return out;
    }

    /** Today every item names its model in {@code items/<id>.json}; before, {@code models/item/<id>.json} was found by the id. */
    private static void itemDefinitions(Map<String, byte[]> out) {
        for (String name : java.util.List.copyOf(out.keySet())) {
            Matcher m = ITEM_MODEL.matcher(name);
            if (!m.matches()) continue;
            putItemDefinition(out, m.group(1), m.group(2));
        }
        // Blocks with no models/item/<id>.json (e.g. subtype items registered via ModelRegistryEvent) fall back to their blockstate's first model.
        Pattern blockstate = Pattern.compile("assets/([^/]+)/blockstates/([^/]+)\\.json");
        for (String name : java.util.List.copyOf(out.keySet())) {
            Matcher m = blockstate.matcher(name);
            if (!m.matches()) continue;
            String namespace = m.group(1), id = m.group(2);
            if (out.containsKey("assets/" + namespace + "/items/" + id + ".json")) continue;
            String model = firstBlockstateModel(out.get(name));
            if (model == null) continue;
            JsonObject itemModel = new JsonObject();
            itemModel.addProperty("parent", model);
            out.putIfAbsent("assets/" + namespace + "/models/item/" + id + ".json", Converter.bytes(itemModel));
            putItemDefinition(out, namespace, id);
        }
    }

    private static void putItemDefinition(Map<String, byte[]> out, String namespace, String id) {
        JsonObject model = new JsonObject();
        model.addProperty("type", "minecraft:model");
        model.addProperty("model", namespace + ":item/" + id);
        JsonObject definition = new JsonObject();
        definition.add("model", model);
        out.putIfAbsent("assets/" + namespace + "/items/" + id + ".json", Converter.bytes(definition));
    }

    private static String firstBlockstateModel(byte[] data) {
        try {
            JsonObject json = Converter.json(data);
            if (json.has("variants") && json.get("variants").isJsonObject()) {
                for (var e : json.getAsJsonObject("variants").entrySet()) {
                    String model = modelOf(first(e.getValue()));
                    if (model != null) return model;
                }
            }
            if (json.has("multipart") && json.get("multipart").isJsonArray()) {
                for (JsonElement part : json.getAsJsonArray("multipart")) {
                    if (!part.isJsonObject() || !part.getAsJsonObject().has("apply")) continue;
                    String model = modelOf(first(part.getAsJsonObject().get("apply")));
                    if (model != null) return model;
                }
            }
        } catch (RuntimeException ignored) { }
        return null;
    }

    private static String modelOf(JsonObject variant) {
        return variant.has("model") && variant.get("model").isJsonPrimitive() ? variant.get("model").getAsString() : null;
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
        if (json.has("variants")) {
            JsonObject out = new JsonObject();
            for (var e : json.getAsJsonObject("variants").entrySet()) {
                each(e.getValue(), this::variant);
                out.add(e.getKey().equals("normal") ? "" : stateKey(e.getKey()), e.getValue());
            }
            json.add("variants", out);
        }
        if (json.has("multipart")) {
            for (JsonElement part : json.getAsJsonArray("multipart")) each(part.getAsJsonObject().get("apply"), this::variant);
        }
    }

    /**
     * Forge's own blockstate format: defaults, overridden by variants named either by a whole state ({@code a=x,b=y}) or
     * by one property's value. Textures a variant sets become a small model of their own.
     */
    private JsonObject forge(String file, JsonObject json, Map<String, byte[]> out, Map<String, JsonObject> inventoryColours) {
        Matcher m = Pattern.compile("assets/([^/]+)/blockstates/(.+)\\.json").matcher(file);
        if (!m.matches()) return json;
        String namespace = m.group(1), name = m.group(2);
        JsonObject defaults = json.has("defaults") ? json.getAsJsonObject("defaults") : new JsonObject();
        JsonObject variants = json.has("variants") ? json.getAsJsonObject("variants") : new JsonObject();
        Map<String, JsonObject> states = new LinkedHashMap<>();
        Map<String, JsonObject> byProperty = new LinkedHashMap<>();
        for (var e : variants.entrySet()) {
            String key = e.getKey();
            if (key.equals("inventory")) continue;
            if (key.contains("=") || key.equals("normal")) states.put(key.equals("normal") ? "" : key, first(e.getValue()));
            else if (e.getValue().isJsonObject()) byProperty.put(key, e.getValue().getAsJsonObject());
        }
        if (!byProperty.isEmpty()) {
            Map<String, JsonObject> combined = new LinkedHashMap<>();
            combined.put("", new JsonObject());
            for (var property : byProperty.entrySet()) {
                Map<String, JsonObject> next = new LinkedHashMap<>();
                for (var so : combined.entrySet()) {
                    for (var value : property.getValue().entrySet()) {
                        next.put((so.getKey().isEmpty() ? "" : so.getKey() + ",") + property.getKey() + "=" + value.getKey(),
                                merge(so.getValue(), first(value.getValue())));
                    }
                }
                combined = next;
                if (combined.size() > 4096) throw new IllegalStateException("too many states");
            }
            combined.forEach(states::putIfAbsent);
        }
        if (states.isEmpty()) states.put("", new JsonObject());
        JsonObject converted = new JsonObject();
        states.forEach((key, own) -> {
            JsonObject variant = forgeVariant(file, namespace, name, merge(defaults, own), out);
            if (variant != null) converted.add(stateKey(key), variant);
        });
        JsonElement inventory = variants.get("inventory");
        // A bare item stack had metadata zero. Some inventory models inherit a block model but
        // leave its dye slots for the colour variant. Only fill slots on that same parent.
        JsonElement colours = variants.has("colour") ? variants.get("colour") : variants.get("color");
        if (colours != null && colours.isJsonObject() && colours.getAsJsonObject().has("0")) {
            JsonObject zero = first(colours.getAsJsonObject().get("0"));
            JsonObject base = inventory == null ? defaults.deepCopy() : merge(defaults, first(inventory));
            if (base.has("model") && zero.has("textures") && !zero.has("model")) {
                variant(base);
                JsonObject colour = new JsonObject(), textures = new JsonObject();
                colour.add("parent", base.get("model"));
                zero.getAsJsonObject("textures").entrySet().forEach(t -> {
                    if (t.getValue().isJsonPrimitive()) textures.addProperty(t.getKey(), texture(file, t.getValue().getAsString()));
                });
                colour.add("textures", textures);
                inventoryColours.put("assets/" + namespace + "/models/item/" + name + ".json", colour);
            }
        }
        if (inventory != null) {
            JsonObject item = forgeVariant(file, namespace, name, merge(defaults, first(inventory)), out);
            if (item != null) {
                JsonObject model = new JsonObject();
                model.addProperty("parent", item.get("model").getAsString());
                out.putIfAbsent("assets/" + namespace + "/models/item/" + name + ".json", Converter.bytes(model));
            }
        }
        JsonObject result = new JsonObject();
        result.add("variants", converted);
        return result;
    }

    /** The dye colour 1.12.2 called silver is light_gray. */
    private static String stateKey(String key) {
        return key.replaceAll("\\b(colou?r)=silver\\b", "$1=light_gray");
    }

    private static JsonObject first(JsonElement oneOrList) {
        if (oneOrList.isJsonArray()) return oneOrList.getAsJsonArray().isEmpty() ? new JsonObject() : first(oneOrList.getAsJsonArray().get(0));
        return oneOrList.isJsonObject() ? oneOrList.getAsJsonObject() : new JsonObject();
    }

    private static JsonObject merge(JsonObject under, JsonObject over) {
        JsonObject out = under.deepCopy();
        for (var e : over.entrySet()) {
            if (e.getKey().equals("textures") && out.has("textures")) {
                e.getValue().getAsJsonObject().entrySet().forEach(t -> out.getAsJsonObject("textures").add(t.getKey(), t.getValue()));
            } else {
                out.add(e.getKey(), e.getValue().deepCopy());
            }
        }
        return out;
    }

    /** One variant in the game's format, or null if it names no model. */
    private JsonObject forgeVariant(String file, String namespace, String name, JsonObject merged, Map<String, byte[]> out) {
        if (!merged.has("model")) {
            problems.add(file + ": a variant without a model");
            return null;
        }
        if (merged.has("submodel")) problems.add(file + ": Forge submodels are left out");
        JsonObject v = new JsonObject();
        v.add("model", merged.get("model"));
        variant(v);
        if (merged.has("textures")) {
            JsonObject textures = new JsonObject();
            merged.getAsJsonObject("textures").entrySet().forEach(t -> {
                if (t.getValue().isJsonPrimitive()) textures.addProperty(t.getKey(), texture(file, t.getValue().getAsString()));
            });
            JsonObject model = new JsonObject();
            model.add("parent", v.get("model"));
            model.add("textures", textures);
            String path = "uc_generated/" + name + "_" + Integer.toHexString(model.toString().hashCode());
            out.put("assets/" + namespace + "/models/block/" + path + ".json", Converter.bytes(model));
            v.addProperty("model", namespace + ":block/" + path);
        }
        for (String keep : new String[] {"x", "y", "uvlock"}) {
            if (merged.has(keep) && merged.get(keep).isJsonPrimitive()) v.add(keep, merged.get(keep));
        }
        return v;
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

    private void model(String file, JsonObject json, Map<String, byte[]> files) {
        if (ITEM_MODEL.matcher(file).matches() && json.has("parent") && json.get("parent").isJsonPrimitive()) {
            String parent = json.get("parent").getAsString();
            if (parent.endsWith("_pre") && parent.contains(":block/")) {
                String path = "assets/" + parent.replace(":", "/models/");
                if (!files.containsKey(path + ".json") && files.containsKey(path.substring(0, path.length() - 4) + ".json")) {
                    json.addProperty("parent", parent.substring(0, parent.length() - 4));
                }
            }
        }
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
            Map.entry("itemframe_background", "item_frame"), Map.entry("fire_layer_0", "fire_0"), Map.entry("fire_layer_1", "fire_1"),
            Map.entry("stonebrick", "stone_bricks"), Map.entry("brick", "bricks"), Map.entry("nether_brick", "nether_bricks"),
            Map.entry("quartz_block_lines_top", "quartz_pillar_top"), Map.entry("quartz_block_lines", "quartz_pillar"),
            Map.entry("furnace_front_off", "furnace_front"), Map.entry("hardened_clay", "terracotta"),
            Map.entry("stone_slab_top", "smooth_stone"), Map.entry("stone_slab_side", "smooth_stone_slab_side"),
            Map.entry("noteblock", "note_block"), Map.entry("trapdoor", "oak_trapdoor"), Map.entry("web", "cobweb"),
            Map.entry("grass_top", "grass_block_top"), Map.entry("grass_side", "grass_block_side"),
            Map.entry("door_wood_upper", "oak_door_top"), Map.entry("door_wood_lower", "oak_door_bottom"),
            Map.entry("door_iron_upper", "iron_door_top"), Map.entry("door_iron_lower", "iron_door_bottom"),
            Map.entry("anvil_base", "anvil"), Map.entry("anvil_top_damaged_0", "anvil_top"), Map.entry("quartz_block_chiseled", "chiseled_quartz_block"),
            Map.entry("stonebrick_mossy", "mossy_stone_bricks"), Map.entry("stonebrick_cracked", "cracked_stone_bricks"),
            Map.entry("cobblestone_mossy", "mossy_cobblestone"), Map.entry("sandstone_normal", "sandstone"),
            Map.entry("torch_on", "torch"), Map.entry("redstone_torch_on", "redstone_torch"));

    /** The game's own textures that 1.13 renamed, the ones mod models commonly borrow. */
    static String flattened(String name) {
        String colour = name.replace("silver", "light_gray");
        String wood = name.replace("big_oak", "dark_oak");
        Matcher m;
        if ((m = Pattern.compile("stone_(granite|diorite|andesite)(_smooth)?").matcher(name)).matches()) return (m.group(2) == null ? "" : "polished_") + m.group(1);
        if ((m = Pattern.compile("shulker_top_(.+)").matcher(colour)).matches()) return m.group(1) + "_shulker_box";
        if ((m = Pattern.compile("leaves_(.+)").matcher(wood)).matches()) return m.group(1) + "_leaves";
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
