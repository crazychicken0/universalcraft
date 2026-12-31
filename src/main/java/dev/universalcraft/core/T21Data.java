package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loot tables, predicates, item modifiers, advancements and loot modifiers of older versions in the target's format.
 * The game skips what it does not know inside these without a word, so an old file that parses can still drop every
 * condition. The changes, by the version that made them:
 * <ul>
 * <li>1.20.5: item predicates ("tag", "enchantments", "nbt", "potion", "durability"), item stacks, set_nbt, copy_nbt.</li>
 * <li>1.21: looting_enchant and random_chance_with_looting; block predicates' "tag".</li>
 * <li>1.21.5: advancement backgrounds are texture ids.</li>
 * <li>26.2: entity predicate keys are namespaced, "type" is "entity_type", "type_specific" is one key per kind.</li>
 * <li>26.3: "condition" is "type" and "conditions" one "condition"; "function" is "type" and "functions" "modifier";
 *     block_state_property is match_block; advancements take one condition where they took a list or an entity.</li>
 * <li>26.1: filtered's "modifier" is "on_pass"; time_check names its clock.</li>
 * <li>26.3: tag entries take "items"; number providers are no longer read without a "type"; value_check is
 *     int_value_check; "reference" is gone, the id stands where the object did; four triggers' block, recipe and
 *     loot table keys.</li>
 * </ul>
 * include_additional_cost_component of the enchant functions (26.1) is false when left out: the old behaviour.
 * What has no translation is reported by file name, and is made something the game refuses to load, never something it
 * reads as "anything".
 */
public final class T21Data {
    private static final Pattern FILE = Pattern.compile("data/[^/]+/(loot_table|predicate|item_modifier|advancement|loot_modifiers|trim_material)/.+\\.json");
    /** Criterion condition keys holding an entity (conditions list or entity predicate). */
    private static final Set<String> ENTITY_KEYS = Set.of("player", "entity", "parent", "partner", "child", "villager",
            "zombie", "source_entity", "projectile", "lightning", "bystander", "shooter");
    private static final Set<String> ITEM_KEYS = Set.of("item", "rod");
    private static final Set<String> ADDITIONAL_TOOLTIP_COMPONENTS = Set.of("minecraft:banner_patterns", "minecraft:bees",
            "minecraft:block_entity_data", "minecraft:block_state", "minecraft:bundle_contents", "minecraft:charged_projectiles",
            "minecraft:container", "minecraft:container_loot", "minecraft:firework_explosion", "minecraft:fireworks",
            "minecraft:instrument", "minecraft:map_id", "minecraft:painting/variant", "minecraft:pot_decorations",
            "minecraft:potion_contents", "minecraft:tropical_fish/pattern", "minecraft:written_book_content");
    private static final Pattern ENCHANTMENT = Pattern.compile("data/[^/]+/enchantment/.+\\.json");
    /** A registry entry that does not exist: a predicate holding it fails to load, with the game naming it. */
    static final String REFUSED = "universalcraft:untranslatable";

    private final String source, target;
    /** Why, and which files. */
    private final Map<String, Set<String>> problems = new TreeMap<>();
    private String file = "";
    private final Set<String> recipes = new java.util.HashSet<>(), recipeNamespaces = new java.util.HashSet<>();
    private final Set<String> trims = new java.util.TreeSet<>();

    private T21Data(String source, String target) {
        this.source = source;
        this.target = target;
    }

    /** Converts these files in place; what cannot be translated becomes a blocker naming the files. */
    static void convert(Map<String, byte[]> files, String source, String target, Report report) {
        if (source == null) return;
        T21Data data = new T21Data(source, target);
        data.renamedIds(files);
        data.renamedTags(files);
        data.boatTags(files);
        data.ownRecipes(files.keySet());
        for (String name : new ArrayList<>(files.keySet())) {
            Matcher m = FILE.matcher(name);
            boolean enchantment = ENCHANTMENT.matcher(name).matches();
            if (!enchantment && !m.matches()) continue;
            JsonElement json;
            try {
                json = JsonParser.parseString(new String(files.get(name), StandardCharsets.UTF_8));
            } catch (RuntimeException e) {
                continue; // the game reports it as it would have
            }
            data.file = name;
            JsonElement out;
            try {
                out = enchantment ? data.requirements(json.deepCopy()) : data.file(m.group(1), json.deepCopy());
            } catch (RuntimeException e) { // a shape nothing here expects
                data.problem("a form that cannot be read");
                continue;
            }
            if (!out.equals(json)) files.put(name, new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
                    .create().toJson(out).getBytes(StandardCharsets.UTF_8));
        }
        if (report != null && !data.trims.isEmpty()) report.warnings.add(data.trims.size() + " trim materials load, but 26.4 ties them to "
                + "ingredient items by a component nothing sets yet, and their colours need the new palette textures: "
                + String.join(", ", data.trims));
        data.problems.forEach((what, in) -> {
            String line = in.size() + " data files use " + what + ", which cannot be translated: " + String.join(", ", in);
            if (report != null) report.blockers.add(line);
        });
        if (Converter.compare(target, "26.3") >= 0) data.leaveOut(files, report);
    }

    /**
     * Since 26.3 these kinds are registries, and one file that does not load stops the whole server. So a file with no
     * translation is left out of the jar, and with it every file that names it, which would stop the server too.
     */
    private void leaveOut(Map<String, byte[]> files, Report report) {
        Set<String> out = new java.util.TreeSet<>(), dependents = new java.util.TreeSet<>();
        problems.values().forEach(out::addAll);
        out.removeIf(name -> !REGISTRY.matcher(name).matches() || files.remove(name) == null);
        if (out.isEmpty()) return;
        Set<String> gone = new java.util.HashSet<>();
        out.forEach(name -> gone.add(reference(name)));
        for (boolean more = true; more; ) {
            more = false;
            for (String name : new ArrayList<>(files.keySet())) {
                if (!REGISTRY.matcher(name).matches()) continue;
                JsonElement json;
                try {
                    json = JsonParser.parseString(new String(files.get(name), StandardCharsets.UTF_8));
                } catch (RuntimeException e) {
                    continue;
                }
                if (!names(json, "", REGISTRY_KIND.apply(name), gone)) continue;
                files.remove(name);
                dependents.add(name);
                gone.add(reference(name));
                more = true;
            }
        }
        if (report == null) return;
        report.blockers.add(out.size() + " data files left out of the converted mod, since one of them would stop the server: " + String.join(", ", out));
        if (!dependents.isEmpty()) report.blockers.add(dependents.size() + " data files left out too, since they name a file left out: " + String.join(", ", dependents));
    }

    private static final Pattern REGISTRY = Pattern.compile("data/([^/]+)/(loot_table|predicate|item_modifier|advancement)/(.+)\\.json");
    private static final java.util.function.UnaryOperator<String> REGISTRY_KIND = name -> name.split("/")[2];

    /** "kind namespace:path" of a registry file. */
    private static String reference(String name) {
        Matcher m = REGISTRY.matcher(name);
        if (!m.matches()) throw new IllegalArgumentException(name);
        return m.group(2) + " " + m.group(1) + ":" + m.group(3);
    }

    private static String fullId(String text) {
        return text.indexOf(':') < 0 ? "minecraft:" + text : text;
    }

    /** Whether the JSON, found under {@code key} in a file of {@code kind}, refers to one of {@code gone}. */
    private static boolean names(JsonElement e, String key, String kind, Set<String> gone) {
        if (e.isJsonArray()) {
            for (JsonElement one : e.getAsJsonArray()) if (names(one, key, kind, gone)) return true;
            return false;
        }
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (isString(o, "type") && path(o.get("type").getAsString()).equals("loot_table")) {
                for (String k : java.util.List.of("value", "name")) if (isString(o, k) && gone.contains("loot_table " + fullId(o.get(k).getAsString()))) return true;
            }
            for (var entry : o.entrySet()) if (names(entry.getValue(), entry.getKey(), kind, gone)) return true;
            return false;
        }
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) return false;
        String id = fullId(e.getAsString());
        return switch (key) {
            case "parent" -> kind.equals("advancement") && gone.contains("advancement " + id);
            case "loot" -> gone.contains("loot_table " + id);
            case "condition", "terms", "term", "predicate" -> gone.contains("predicate " + id);
            case "modifier", "on_pass", "on_fail" -> gone.contains("item_modifier " + id);
            default -> false;
        };
    }


    /** One file, by its kind (the folder under the namespace); for tests and for checking a format. */
    public static JsonElement translate(String kind, JsonElement json, String source, String target) {
        return new T21Data(source, target).file(kind, json.deepCopy());
    }

    /**
     * A game tag that was renamed: what a mod adds to it goes into the new one, where the game now reads it (delight41:
     * blocks mushrooms stand on in any light).
     */
    private void renamedTags(Map<String, byte[]> files) {
        if (!since("26.1")) return;
        for (String folder : new String[] {"data/minecraft/tags/block/", "data/minecraft/tags/blocks/"}) {
            byte[] tag = files.remove(folder + "mushroom_grow_block.json");
            if (tag != null) files.put("data/minecraft/tags/block/overrides_mushroom_light_requirement.json", tag);
        }
    }

    private static final Pattern ENTITY_TAG = Pattern.compile("data/[^/]+/tags/entity_type/.+\\.json");
    /** The chest boats of 26.4, by their entity types (the items of its chest_boats tag). */
    private static final String[] CHEST_BOATS = {"oak_chest_boat", "spruce_chest_boat", "birch_chest_boat", "jungle_chest_boat",
            "acacia_chest_boat", "dark_oak_chest_boat", "pale_oak_chest_boat", "mangrove_chest_boat", "bamboo_chest_raft",
            "cherry_chest_boat", "poplar_chest_boat"};

    /**
     * 1.21.2 split the boat and chest boat entities per wood kind. An entity tag's "minecraft:boat" becomes the game's
     * boat tag, and "minecraft:chest_boat" each of the chest boats; the other entries stay (NeoForge's c:boats).
     */
    private void boatTags(Map<String, byte[]> files) {
        if (!since("1.21.2")) return;
        files.replaceAll((name, data) -> {
            if (!ENTITY_TAG.matcher(name).matches()) return data;
            JsonElement json;
            try {
                json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            } catch (RuntimeException e) {
                return data;
            }
            if (!json.isJsonObject() || !json.getAsJsonObject().has("values") || !json.getAsJsonObject().get("values").isJsonArray()) return data;
            JsonArray values = new JsonArray();
            boolean changed = false;
            for (JsonElement v : json.getAsJsonObject().getAsJsonArray("values")) {
                String id = v.isJsonPrimitive() && v.getAsJsonPrimitive().isString() ? v.getAsString() : "";
                if (id.equals("minecraft:boat")) {
                    values.add("#minecraft:boat");
                    changed = true;
                } else if (id.equals("minecraft:chest_boat")) {
                    for (String kind : CHEST_BOATS) values.add("minecraft:" + kind);
                    changed = true;
                } else {
                    values.add(v);
                }
            }
            if (!changed) return data;
            JsonObject out = json.getAsJsonObject().deepCopy();
            out.add("values", values);
            return new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(out).getBytes(StandardCharsets.UTF_8);
        });
    }

    private boolean since(String version) {
        return Converter.compare(source, version) < 0 && Converter.compare(target, version) >= 0;
    }

    private void problem(String what) {
        problems.computeIfAbsent(what, k -> new java.util.TreeSet<>()).add(file);
    }

    private JsonElement file(String kind, JsonElement json) {
        return switch (kind) {
            case "trim_material" -> json.isJsonObject() ? trimMaterial(json.getAsJsonObject()) : json;
            case "predicate" -> json.isJsonArray() && since("26.3") ? one(conditions(json.getAsJsonArray())) : any(json);
            case "item_modifier" -> json.isJsonArray() ? functions(json.getAsJsonArray()) : json.isJsonObject() ? function(json.getAsJsonObject()) : json;
            case "advancement" -> json.isJsonObject() ? advancement(json.getAsJsonObject()) : json;
            default -> any(json);
        };
    }

    /** Item and block ids the game has renamed, wherever a data file names one exactly (tinkers23). */
    private void renamedIds(Map<String, byte[]> files) {
        Map<String, String> renamed = new java.util.LinkedHashMap<>();
        if (since("1.20.3")) renamed.put("\"minecraft:grass\"", "\"minecraft:short_grass\"");
        if (since("1.20.5")) renamed.put("\"minecraft:scute\"", "\"minecraft:turtle_scute\"");
        if (since("1.21.9")) renamed.put("\"minecraft:chain\"", "\"minecraft:iron_chain\"");
        if (since("26.4")) {
            renamed.put("\"minecraft:flowing_water\"", "\"minecraft:water\""); // one fluid each since 26.4
            renamed.put("\"minecraft:flowing_lava\"", "\"minecraft:lava\"");
            renamed.put("\"#minecraft:enchantable/sword\"", "\"#minecraft:swords\""); // 1.21.1's sword tag, by its items
        }
        if (renamed.isEmpty()) return;
        files.replaceAll((name, data) -> {
            if (!name.startsWith("data/") || !name.endsWith(".json")) return data;
            String text = new String(data, StandardCharsets.UTF_8), out = text;
            for (var e : renamed.entrySet()) out = out.replace(e.getKey(), e.getValue());
            return out.equals(text) ? data : out.getBytes(StandardCharsets.UTF_8);
        });
    }

    /** 26.4 names a palette where 1.20.1 had an asset name; the ingredient item is no longer part of the file. */
    private JsonObject trimMaterial(JsonObject o) {
        if (!since("26.4") || o.has("palette_id") || !isString(o, "asset_name")) return o;
        o.addProperty("palette_id", file.split("/")[1] + ":trim/" + o.get("asset_name").getAsString());
        trims.add(file);
        return o;
    }

    /** An enchantment (data since 1.21) holds loot conditions under "requirements"; the rest of it is its own format. */
    private JsonElement requirements(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement x : e.getAsJsonArray()) out.add(requirements(x));
            return out;
        }
        if (!e.isJsonObject()) return e;
        JsonObject out = new JsonObject();
        for (var x : e.getAsJsonObject().entrySet()) {
            out.add(x.getKey(), x.getKey().equals("requirements") ? any(x.getValue()) : requirements(x.getValue()));
        }
        return out;
    }

    // ---- loot ----

    /** Anything that may hold loot: tables, pools, entries, and mods' own objects. */
    private JsonElement any(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement x : e.getAsJsonArray()) out.add(any(x));
            return out;
        }
        if (!e.isJsonObject()) return e;
        JsonObject o = e.getAsJsonObject();
        if (isString(o, "condition")) return condition(o);
        if (isString(o, "function")) return function(o);
        String type = isString(o, "type") ? o.get("type").getAsString() : "";
        boolean vanillaOwner = vanilla(type);
        // A mod's serializer from before 1.20.5 reads its own JSON, so its "conditions" list stays what it is called.
        boolean keeps = !vanillaOwner && Converter.compare(source, "1.20.5") < 0 || file.contains("/loot_modifiers/");
        JsonObject out = new JsonObject();
        for (var x : o.entrySet()) {
            String key = x.getKey();
            JsonElement v = x.getValue();
            if (key.equals("fabric:load_conditions")) {
                out.add(key, v.deepCopy());
            } else if (key.equals("conditions") && v.isJsonArray()) {
                JsonArray list = conditions(v.getAsJsonArray());
                if (keeps || !since("26.3")) out.add("conditions", list);
                else if (!list.isEmpty()) out.add("condition", one(list));
            } else if (key.equals("functions") && v.isJsonArray()) {
                JsonArray list = functions(v.getAsJsonArray());
                if (keeps || !since("26.3")) out.add("functions", list);
                else if (!list.isEmpty()) out.add("modifier", list.size() == 1 ? list.get(0) : list);
            } else if ((key.equals("rolls") || key.equals("bonus_rolls")) && o.has("entries")) {
                out.add(key, provider(v));
            } else {
                out.add(key, any(v));
            }
        }
        if (vanillaOwner && isString(out, "name")) {
            if (path(type).equals("loot_table") && since("1.20.5")) rename(out, "name", "value");
        // A block without an item drops "air", which 26.3 refuses; the empty entry is the same nothing.
        if (path(type).equals("item") && since("26.3") && isString(out, "name") && path(out.get("name").getAsString()).equals("air")) {
            out.addProperty("type", "minecraft:empty");
            out.remove("name");
        }
            else if (path(type).equals("tag") && since("26.3")) out.addProperty("items", "#" + out.remove("name").getAsString());
        }
        return out;
    }

    /** A number where the game takes a provider: since 26.3, {"min", "max"} needs its uniform type. */
    private JsonElement provider(JsonElement v) {
        if (!since("26.3") || !v.isJsonObject()) return any(v);
        JsonObject o = any(v).getAsJsonObject(), out = new JsonObject();
        if (!o.has("type") && o.has("min") && o.has("max")) out.addProperty("type", "minecraft:uniform");
        for (var x : o.entrySet()) {
            String k = x.getKey();
            out.add(k, Set.of("min", "max", "n", "p").contains(k) ? provider(x.getValue()) : x.getValue());
        }
        if (isString(out, "type") && out.get("type").getAsString().endsWith("score") && out.has("scale")) {
            if (out.remove("scale").getAsDouble() != 1) {
                problem("a score number provider with a scale");
                out.addProperty("type", REFUSED);
            }
        }
        return out;
    }

    private void provider(JsonObject o, String key) {
        if (o.has(key)) o.add(key, provider(o.get(key)));
    }

    private JsonArray conditions(JsonArray list) {
        JsonArray out = new JsonArray();
        for (JsonElement x : list) out.add(any(x));
        return out;
    }

    private JsonArray functions(JsonArray list) {
        JsonArray out = new JsonArray();
        for (JsonElement x : list) {
            if (!x.isJsonObject()) {
                out.add(any(x));
                continue;
            }
            JsonObject old = x.getAsJsonObject();
            out.add(function(old));
            JsonElement tooltip = hiddenAdditionalTooltip(old);
            if (tooltip != null) out.add(tooltip);
        }
        return out;
    }

    /** 26.4 moved hide_additional_tooltip to tooltip_display.hidden_components. */
    private JsonElement hiddenAdditionalTooltip(JsonObject old) {
        if (!since("26.4") || !isString(old, "function") || !path(old.get("function").getAsString()).equals("copy_components")
                || !old.has("include") || !old.get("include").isJsonArray()) return null;
        JsonArray hidden = new JsonArray();
        boolean found = false;
        for (JsonElement value : old.getAsJsonArray("include")) {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) continue;
            String component = value.getAsString();
            if (component.equals("minecraft:hide_additional_tooltip")) found = true;
            else if (ADDITIONAL_TOOLTIP_COMPONENTS.contains(component) && !hidden.contains(value)) hidden.add(value);
        }
        if (!found || hidden.isEmpty()) return null;
        JsonObject display = new JsonObject();
        display.add("hidden_components", hidden);
        JsonObject components = new JsonObject();
        components.add("minecraft:tooltip_display", display);
        JsonObject function = new JsonObject();
        function.addProperty("type", "minecraft:set_components");
        function.add("components", components);
        return function;
    }

    /** The one condition a list means. */
    private static JsonElement one(JsonArray list) {
        if (list.size() == 1) return list.get(0);
        JsonObject all = new JsonObject();
        all.addProperty("type", "minecraft:all_of");
        all.add("terms", list);
        return all;
    }

    private static boolean isString(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() && o.getAsJsonPrimitive(key).isString();
    }

    private static boolean vanilla(String type) {
        return !type.contains(":") || type.startsWith("minecraft:");
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static String id(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    /** A loot condition written with the "condition" key. */
    private JsonElement condition(JsonObject old) {
        String type = old.get("condition").getAsString();
        if (since("26.3") && type.equals("neoforge:can_item_perform_ability")) {
            JsonObject never = new JsonObject();
            never.addProperty("type", "minecraft:any_of");
            never.add("terms", new JsonArray());
            return never;
        }
        boolean vanilla = vanilla(type);
        JsonObject o = new JsonObject();
        o.addProperty(since("26.3") ? "type" : "condition", type);
        for (var x : old.entrySet()) {
            if (x.getKey().equals("condition")) continue;
            if (o.has(x.getKey())) problem("a loot condition with a 'type' of its own (" + type + ")");
            else o.add(x.getKey(), x.getValue());
        }
        if (!vanilla) {
            for (String k : Set.copyOf(o.keySet())) if (k.equals("term") || k.equals("terms")) o.add(k, any(o.get(k)));
            return o;
        }
        String key = since("26.3") ? "type" : "condition";
        switch (path(type)) {
            case "alternative" -> o.addProperty(key, "minecraft:any_of");
            case "block_state_property" -> {
                if (since("26.3")) {
                    o.addProperty(key, "minecraft:match_block");
                    rename(o, "block", "blocks");
                    rename(o, "properties", "state");
                }
            }
            case "match_tool" -> {
                if (o.has("predicate")) o.add("predicate", item(o.getAsJsonObject("predicate")));
            }
            case "entity_properties" -> {
                // client27: 1.21 renamed the entities of a loot context.
                if (since("1.21") && o.has("entity") && o.get("entity").isJsonPrimitive()) {
                    String who = o.get("entity").getAsString();
                    if (who.equals("killer")) o.addProperty("entity", "attacker");
                    else if (who.equals("direct_killer")) o.addProperty("entity", "direct_attacker");
                    else if (who.equals("killer_player")) o.addProperty("entity", "attacking_player");
                }
                if (o.has("predicate")) o.add("predicate", entity(o.getAsJsonObject("predicate")));
            }
            case "damage_source_properties" -> {
                if (o.has("predicate")) o.add("predicate", damageSource(o.getAsJsonObject("predicate")));
            }
            case "location_check" -> {
                if (o.has("predicate")) o.add("predicate", location(o.getAsJsonObject("predicate")));
            }
            case "random_chance_with_looting" -> {
                if (since("1.21")) {
                    double chance = o.get("chance").getAsDouble(), more = o.get("looting_multiplier").getAsDouble();
                    o.remove("chance");
                    o.remove("looting_multiplier");
                    o.addProperty(key, "minecraft:random_chance_with_enchanted_bonus");
                    o.addProperty("enchantment", "minecraft:looting");
                    o.addProperty("unenchanted_chance", chance);
                    JsonObject linear = new JsonObject();
                    linear.addProperty("type", "minecraft:linear");
                    linear.addProperty("base", chance + more);
                    linear.addProperty("per_level_above_first", more);
                    o.add("enchanted_chance", linear);
                }
            }
            case "random_chance" -> provider(o, "chance");
            case "value_check" -> {
                provider(o, "value");
                bounds(o, "range");
                if (since("26.3")) { // the old check rounded the value to an int before comparing
                    o.addProperty(key, "minecraft:int_value_check");
                    rename(o, "range", "test");
                }
            }
            case "time_check" -> {
                if (since("26.1") && !o.has("clock")) o.addProperty("clock", "minecraft:overworld");
                bounds(o, "value");
            }
            case "reference" -> {
                if (since("26.3")) return listOf("minecraft:all_of", "terms", o.get("name"));
            }
            case "killed_by_player" -> {
                if (o.has("inverse")) {
                    boolean inverse = o.remove("inverse").getAsBoolean();
                    if (inverse) {
                        JsonObject not = new JsonObject();
                        not.addProperty(key, "minecraft:inverted");
                        not.add("term", o);
                        return not;
                    }
                }
            }
            default -> {
                for (String k : Set.copyOf(o.keySet())) if (k.equals("term") || k.equals("terms")) o.add(k, any(o.get(k)));
            }
        }
        return o;
    }

    /** A loot function written with the "function" key. */
    private JsonObject function(JsonObject old) {
        if (!isString(old, "function")) return any(old).getAsJsonObject();
        String type = old.get("function").getAsString();
        boolean vanilla = vanilla(type);
        String key = since("26.3") ? "type" : "function";
        JsonObject o = new JsonObject();
        o.addProperty(key, type);
        boolean keeps = !vanilla && Converter.compare(source, "1.20.5") < 0;
        for (var x : old.entrySet()) {
            String k = x.getKey();
            JsonElement v = x.getValue();
            if (k.equals("function")) continue;
            if (k.equals(key)) { // from 26.3 "type" names the function; set_loot_table and set_contents had one of their own
                if (!vanilla) problem("a mod's loot function with a 'type' of its own (" + type + ")");
                continue;
            }
            if (k.equals("include") && since("26.4") && path(type).equals("copy_components") && v.isJsonArray()) {
                JsonArray include = new JsonArray();
                for (JsonElement component : v.getAsJsonArray()) {
                    if (!component.isJsonPrimitive() || !component.getAsJsonPrimitive().isString()
                            || !component.getAsString().equals("minecraft:hide_additional_tooltip")) include.add(component);
                }
                o.add(k, include);
                continue;
            }
            if (k.equals("conditions") && v.isJsonArray()) {
                JsonArray list = conditions(v.getAsJsonArray());
                if (keeps || !since("26.3")) o.add(k, list);
                else if (!list.isEmpty()) o.add("condition", one(list));
            } else {
                o.add(k, any(v));
            }
        }
        if (!vanilla) return o;
        switch (path(type)) {
            case "set_nbt" -> {
                if (since("1.20.5")) o.addProperty(key, "minecraft:set_custom_data");
            }
            case "copy_nbt" -> {
                if (since("1.20.5")) o.addProperty(key, "minecraft:copy_custom_data");
            }
            case "looting_enchant" -> {
                if (since("1.21")) {
                    o.addProperty(key, "minecraft:enchanted_count_increase");
                    o.addProperty("enchantment", "minecraft:looting");
                    provider(o, "count");
                }
            }
            case "enchant_randomly" -> {
                if (since("1.20.5")) {
                    JsonElement list = o.remove("enchantments");
                    o.add("options", list != null ? list : new JsonPrimitive("#minecraft:on_random_loot"));
                }
            }
            case "enchant_with_levels" -> {
                if (since("1.20.5")) {
                    JsonElement treasure = o.remove("treasure");
                    o.addProperty("options", treasure != null && treasure.getAsBoolean() ? "#minecraft:on_random_loot" : "#minecraft:in_enchanting_table");
                }
            }
            case "set_loot_table" -> {
                if (since("26.3")) rename(o, "name", "loot_table_id");
            }
            case "set_contents" -> {
                if (since("1.20.5") && !o.has("component")) {
                    o.remove("type");
                    o.addProperty(key, type);
                    problem("the loot function set_contents, whose component is not known");
                    o.addProperty("component", REFUSED);
                }
            }
            case "reference" -> {
                if (since("26.3")) {
                    JsonObject sequence = listOf("minecraft:sequence", "functions", o.remove("name"));
                    if (o.has("condition")) sequence.add("condition", o.get("condition"));
                    return sequence;
                }
            }
            case "filtered" -> {
                if (since("26.1")) rename(o, "modifier", "on_pass");
            }
            case "set_count" -> provider(o, "count");
            case "limit_count" -> bounds(o, "limit");
            case "set_damage" -> provider(o, "damage");
            case "set_ominous_bottle_amplifier" -> provider(o, "amplifier");
            case "set_random_dyes" -> provider(o, "number_of_dyes");
            case "exploration_map" -> {
                if (since("26.3") && isString(o, "destination") && o.get("destination").getAsString().equals("minecraft:village")) {
                    o.addProperty("destination", "#minecraft:village");
                }
            }
            case "set_attributes" -> {
                attributes(o);
                each(o, "modifiers", "amount");
            }
            case "set_stew_effect" -> each(o, "effects", "duration");
            default -> {
            }
        }
        if (path(type).equals("enchant_with_levels")) provider(o, "levels");
        if (path(type).equals("set_enchantments") && o.has("enchantments") && o.get("enchantments").isJsonObject()) {
            JsonObject levels = o.getAsJsonObject("enchantments");
            for (String k : Set.copyOf(levels.keySet())) provider(levels, k);
        }
        return o;
    }

    /** set_attributes' modifiers: 1.20.5 renamed the operations, 1.21 gave each an id for its name and uuid, 1.21.2 dropped the attributes' prefixes. */
    private void attributes(JsonObject o) {
        if (!o.has("modifiers") || !o.get("modifiers").isJsonArray()) return;
        JsonArray list = new JsonArray();
        int index = 0;
        for (JsonElement x : o.getAsJsonArray("modifiers")) {
            index++;
            if (!x.isJsonObject()) {
                list.add(x);
                continue;
            }
            JsonObject m = x.getAsJsonObject().deepCopy();
            if (since("1.20.5") && isString(m, "operation")) {
                String operation = m.get("operation").getAsString();
                if (operation.equals("addition")) m.addProperty("operation", "add_value");
                else if (operation.equals("multiply_base")) m.addProperty("operation", "add_multiplied_base");
                else if (operation.equals("multiply_total")) m.addProperty("operation", "add_multiplied_total");
            }
            if (since("1.21") && (m.has("name") || !isString(m, "id") || !m.get("id").getAsString().contains(":"))) {
                // The old id was a uuid, one per modifier; without one, the name and the place in the list tell them apart.
                String id = isString(m, "id") ? m.get("id").getAsString() : (isString(m, "name") ? m.get("name").getAsString() : "modifier") + "_" + index;
                m.remove("name");
                m.addProperty("id", "universalcraft:" + id.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_"));
            }
            if (since("1.21.2") && isString(m, "attribute")) {
                m.addProperty("attribute", m.get("attribute").getAsString().replaceFirst("^(minecraft:)?(generic|player|zombie|horse)\\.", "$1"));
            }
            list.add(m);
        }
        o.add("modifiers", list);
    }

    /** A {"min", "max"} range: itself a range, but its two ends are providers. */
    private void bounds(JsonObject o, String key) {
        if (!o.has(key) || !o.get(key).isJsonObject()) return;
        JsonObject range = o.getAsJsonObject(key).deepCopy();
        provider(range, "min");
        provider(range, "max");
        o.add(key, range);
    }

    private void each(JsonObject o, String list, String key) {
        if (!o.has(list) || !o.get(list).isJsonArray()) return;
        for (JsonElement x : o.getAsJsonArray(list)) if (x.isJsonObject()) provider(x.getAsJsonObject(), key);
    }

    private static JsonObject listOf(String type, String key, JsonElement only) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        JsonArray list = new JsonArray();
        list.add(only);
        o.add(key, list);
        return o;
    }

    private static void rename(JsonObject o, String from, String to) {
        if (o.has(from)) o.add(to, o.remove(from));
    }

    // ---- predicates ----

    private JsonObject item(JsonObject old) {
        if (!since("1.20.5")) return old;
        // tinkers23: a mod's own kind of predicate (26.4 has T23ItemPredicate to run it): kept whole.
        if (since("26.1") && old.has("type") && old.get("type").isJsonPrimitive()) {
            JsonObject whole = new JsonObject(), own = new JsonObject();
            own.add("universalcraft:forge_item", old.deepCopy());
            whole.add("predicates", own);
            return whole;
        }
        JsonObject out = new JsonObject(), parts = old.has("predicates") ? old.getAsJsonObject("predicates").deepCopy() : new JsonObject();
        for (var x : old.entrySet()) {
            String key = x.getKey();
            JsonElement v = x.getValue();
            if (v.isJsonNull()) continue;
            switch (key) {
                case "items", "count", "components" -> out.add(key, v);
                case "predicates" -> {
                }
                case "tag" -> {
                    if (old.has("items")) problem("an item predicate with both items and a tag");
                    out.addProperty("items", "#" + v.getAsString());
                }
                case "durability" -> {
                    JsonObject damage = new JsonObject();
                    damage.add("durability", v);
                    parts.add("minecraft:damage", damage);
                }
                case "enchantments", "stored_enchantments" -> {
                    JsonArray list = new JsonArray();
                    for (JsonElement e : v.getAsJsonArray()) {
                        JsonObject one = e.getAsJsonObject().deepCopy();
                        rename(one, "enchantment", "enchantments");
                        list.add(one);
                    }
                    parts.add("minecraft:" + key, list);
                }
                case "potion" -> parts.add("minecraft:potion_contents", v);
                case "nbt" -> parts.add("minecraft:custom_data", v);
                case "type" -> {
                    problem("the item predicate type " + v.getAsString());
                    parts.addProperty(REFUSED, true);
                }
                default -> {
                    // A mod's predicate of its own type: its other fields go with it.
                    if (!old.has("type")) {
                        problem("an item predicate with '" + key + "'");
                        parts.addProperty(REFUSED, true);
                    }
                }
            }
        }
        if (!parts.isEmpty()) out.add("predicates", parts);
        return out;
    }

    private JsonObject block(JsonObject old) {
        if (!since("1.21") || !old.has("tag")) return old;
        JsonObject out = old.deepCopy();
        out.addProperty("blocks", "#" + out.remove("tag").getAsString());
        return out;
    }

    private JsonObject location(JsonObject old) {
        JsonObject out = old.deepCopy();
        if (out.has("block") && out.get("block").isJsonObject()) out.add("block", block(out.getAsJsonObject("block")));
        if (since("1.20.5")) {
            rename(out, "biome", "biomes");
            rename(out, "structure", "structures");
        }
        return out;
    }

    private JsonObject damageSource(JsonObject old) {
        JsonObject out = old.deepCopy();
        // client27: a tag predicate's "id" is a holder set since 26.1, where a tag is written "#id".
        if (since("26.1") && out.has("tags") && out.get("tags").isJsonArray()) {
            for (JsonElement e : out.getAsJsonArray("tags")) {
                JsonObject tag = e.getAsJsonObject();
                if (tag.has("id") && !tag.get("id").getAsString().startsWith("#")) tag.addProperty("id", "#" + tag.get("id").getAsString());
            }
        }
        for (String k : Set.of("direct_entity", "source_entity")) {
            if (out.has(k) && out.get(k).isJsonObject()) out.add(k, entity(out.getAsJsonObject(k)));
        }
        return out;
    }

    private JsonObject entity(JsonObject old) {
        JsonObject out = new JsonObject();
        boolean namespaced = since("26.2");
        for (var x : old.entrySet()) {
            String key = x.getKey();
            JsonElement v = x.getValue();
            if (v.isJsonNull()) continue;
            String bare = path(key);
            switch (bare) {
                case "vehicle", "passenger", "targeted_entity" -> v = entity(v.getAsJsonObject());
                case "equipment" -> {
                    JsonObject slots = new JsonObject();
                    for (var slot : v.getAsJsonObject().entrySet()) slots.add(slot.getKey(), item(slot.getValue().getAsJsonObject()));
                    v = slots;
                }
                case "location", "stepping_on" -> v = location(v.getAsJsonObject());
                default -> {
                }
            }
            if (!namespaced) {
                out.add(key, v);
                continue;
            }
            if (bare.equals("type")) {
                out.add("minecraft:entity_type", v);
            } else if (bare.equals("type_specific")) {
                JsonObject specific = v.getAsJsonObject().deepCopy();
                String kind = path(specific.remove("type").getAsString());
                if (kind.equals("slime")) kind = "cube_mob";
                if (specific.has("looking_at")) specific.add("looking_at", entity(specific.getAsJsonObject("looking_at")));
                if (Set.of("player", "fishing_hook", "lightning", "raider", "sheep", "cube_mob").contains(kind)) {
                    out.add("minecraft:type_specific/" + kind, specific);
                } else {
                    problem("the entity predicate type_specific " + kind);
                    out.addProperty(REFUSED, true);
                }
            } else {
                out.add(id(key), v);
            }
        }
        return out;
    }

    // ---- advancements ----

    private JsonObject advancement(JsonObject a) {
        if (a.has("advancements") && !a.has("criteria")) {
            // Forge's list of alternatives, the first passing one wins. With one, it is that advancement with those
            // conditions, which OldRecipes then turns into Fabric's.
            JsonArray entries = a.getAsJsonArray("advancements");
            // Alternatives that all give the same advancement are that advancement when any of their conditions pass.
            if (entries.isEmpty() || !sameAdvancement(entries)) {
                problem("a conditional advancement with several different alternatives (forge:conditional)");
                return a;
            }
            JsonObject one = advancement(entries.get(0).getAsJsonObject().getAsJsonObject("advancement"));
            JsonArray any = new JsonArray();
            for (JsonElement e : entries) {
                JsonElement conditions = e.getAsJsonObject().get("conditions");
                if (entries.size() == 1) {
                    if (conditions != null) one.add("conditions", conditions);
                    return one;
                }
                if (conditions == null || conditions.getAsJsonArray().isEmpty()) return one;
                any.add(typed("forge:and", conditions));
            }
            JsonArray or = new JsonArray();
            or.add(typed("forge:or", any));
            one.add("conditions", or);
            return one;
        }
        if (since("26.4")) missingRecipes(a);
        if (a.has("display")) display(a.getAsJsonObject("display"));
        if (!a.has("criteria")) return a;
        for (var c : a.getAsJsonObject("criteria").entrySet()) {
            JsonObject criterion = c.getValue().getAsJsonObject();
            if (!criterion.has("trigger") || !criterion.has("conditions")) continue;
            String trigger = criterion.get("trigger").getAsString();
            // A mod's trigger reads its own conditions, in the old form (tinkers20).
            if (vanilla(trigger)) criterion.add("conditions", criterion(path(trigger), criterion.getAsJsonObject("conditions")));
        }
        return a;
    }

    private static boolean sameAdvancement(JsonArray alternatives) {
        JsonElement first = alternatives.get(0).getAsJsonObject().get("advancement");
        for (JsonElement e : alternatives) if (!java.util.Objects.equals(first, e.getAsJsonObject().get("advancement"))) return false;
        return first != null;
    }

    private static JsonObject typed(String type, JsonElement values) {
        JsonObject out = new JsonObject();
        out.addProperty("type", type);
        out.add("values", values);
        return out;
    }

    private void ownRecipes(Set<String> names) {
        Pattern recipe = Pattern.compile("data/([^/]+)/recipes?/(.+)\\.json");
        for (String name : names) {
            Matcher m = recipe.matcher(name);
            if (!m.matches()) continue;
            recipes.add(m.group(1) + ":" + m.group(2));
            if (!m.group(1).equals("minecraft")) recipeNamespaces.add(m.group(1));
        }
    }

    /** Whether an advancement names a recipe its own mod does not ship (tinkers23). */
    private boolean missing(String id) {
        String namespace = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
        return file.startsWith("data/" + namespace + "/") && recipeNamespaces.contains(namespace) && !recipes.contains(id);
    }

    /**
     * 26.4 refuses every data pack when an advancement names a recipe there is none of; older games ignored the name.
     * The reward is dropped and the criterion made one that never happens.
     */
    private void missingRecipes(JsonObject a) {
        if (a.has("rewards") && a.getAsJsonObject("rewards").has("recipes")) {
            JsonArray kept = new JsonArray();
            for (JsonElement r : a.getAsJsonObject("rewards").getAsJsonArray("recipes")) if (!missing(r.getAsString())) kept.add(r);
            a.getAsJsonObject("rewards").add("recipes", kept);
        }
        if (!a.has("criteria")) return;
        for (var c : a.getAsJsonObject("criteria").entrySet()) {
            JsonObject criterion = c.getValue().getAsJsonObject();
            if (!isString(criterion, "trigger") || !path(criterion.get("trigger").getAsString()).equals("recipe_unlocked")
                    || !criterion.has("conditions")) continue;
            JsonObject conditions = criterion.getAsJsonObject("conditions");
            if (!isString(conditions, "recipe") || !missing(conditions.get("recipe").getAsString())) continue;
            criterion.addProperty("trigger", "minecraft:impossible");
            criterion.remove("conditions");
        }
    }

    private void display(JsonObject d) {
        if (since("1.20.5") && d.has("icon") && d.get("icon").isJsonObject()) {
            JsonObject icon = d.getAsJsonObject("icon");
            if (icon.has("item")) {
                JsonObject out = new JsonObject();
                out.add("id", icon.get("item"));
                if (icon.has("nbt")) {
                    JsonObject components = new JsonObject();
                    components.add("minecraft:custom_data", icon.get("nbt"));
                    out.add("components", components);
                }
                d.add("icon", out);
            }
        }
        if (since("1.21.5") && d.has("background")) {
            String b = d.get("background").getAsString().replace(":textures/", ":").replaceFirst("^textures/", "").replaceFirst("\\.png$", "");
            d.addProperty("background", b);
        }
    }

    private JsonObject criterion(String trigger, JsonObject old) {
        JsonObject out = new JsonObject();
        for (var x : old.entrySet()) {
            String key = x.getKey();
            JsonElement v = x.getValue();
            if (v.isJsonNull()) continue;
            if (key.equals("location") && v.isJsonArray()) {
                context(out, key, conditions(v.getAsJsonArray()));
            } else if (ENTITY_KEYS.contains(key) && v.isJsonArray()) {
                context(out, key, conditions(v.getAsJsonArray()));
            } else if (ENTITY_KEYS.contains(key) && v.isJsonObject()) {
                JsonObject o = v.getAsJsonObject();
                if (o.isEmpty()) continue;
                JsonObject wrapped = new JsonObject();
                wrapped.addProperty("condition", "minecraft:entity_properties");
                wrapped.addProperty("entity", "this");
                wrapped.add("predicate", o);
                JsonArray list = new JsonArray();
                list.add(condition(wrapped));
                context(out, key, list);
            } else if (key.equals("victims") && v.isJsonArray()) {
                JsonArray all = new JsonArray();
                for (JsonElement victim : v.getAsJsonArray()) {
                    if (!victim.isJsonArray()) {
                        problem("a lightning victim that is not a list of conditions");
                        all.add(victim);
                    } else {
                        JsonArray list = conditions(victim.getAsJsonArray());
                        all.add(since("26.3") ? one(list) : list);
                    }
                }
                out.add(key, all);
            } else if (key.equals("items") && v.isJsonArray()) {
                JsonArray items = new JsonArray();
                for (JsonElement i : v.getAsJsonArray()) items.add(item(i.getAsJsonObject()));
                out.add(key, items);
            } else if (ITEM_KEYS.contains(key) && v.isJsonObject()) {
                out.add(key, item(v.getAsJsonObject()));
            } else if (key.equals("damage") && v.isJsonObject()) {
                JsonObject damage = v.getAsJsonObject().deepCopy();
                if (damage.has("source_entity")) damage.add("source_entity", entity(damage.getAsJsonObject("source_entity")));
                if (damage.has("type")) damage.add("type", damageSource(damage.getAsJsonObject("type")));
                out.add(key, damage);
            } else if (key.equals("killing_blow") && v.isJsonObject()) {
                out.add(key, damageSource(v.getAsJsonObject()));
            } else if (since("26.3") && renamed(trigger, key) != null) {
                out.add(renamed(trigger, key), v);
            } else {
                out.add(key, v);
            }
        }
        return out;
    }

    private static String renamed(String trigger, String key) {
        return switch (trigger + " " + key) {
            case "recipe_unlocked recipe", "recipe_crafted recipe_id" -> "recipes";
            case "player_generates_container_loot loot_table" -> "loot_tables";
            case "bee_nest_destroyed block", "enter_block block", "slide_down_block block" -> "blocks";
            default -> null;
        };
    }

    /** A criterion's list of conditions: from 26.3 one condition, and none means any. */
    private void context(JsonObject out, String key, JsonArray list) {
        if (!since("26.3")) out.add(key, list);
        else if (!list.isEmpty()) out.add(key, one(list));
    }
}
