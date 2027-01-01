package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rewrites the game's own recipe types from the format before 1.20.5 to the one since 1.21.2. The game skips recipes
 * it cannot read with only a log line, so anything that is not understood here is reported.
 */
final class OldRecipes {
    /** Ingredient-bearing field names used by common custom recipe codecs. */
    private static final Set<String> INGREDIENT_FIELDS = Set.of("ingredient", "ingredients", "key", "charge", "shulker");
    private static final Pattern RECIPE = Pattern.compile("data/([^/]+)/recipe/(.+)\\.json");
    private static final Pattern TRIM_PATTERN = Pattern.compile("data/([^/]+)/trim_pattern/(.+)\\.json");
    private static final Pattern OTHER = Pattern.compile("data/[^/]+/(advancement|loot_table|worldgen|predicate|item_modifier)/.+\\.json");
    private static final Set<String> COOKING = Set.of("smelting", "blasting", "smoking", "campfire_cooking");

    private final Set<String> tags;
    private final Map<String, Integer> problems = new TreeMap<>();
    private static final Pattern ADVANCEMENT = Pattern.compile("data/[^/]+/advancements?/.+\\.json");
    private boolean fabricConditions;
    private boolean codecIngredients;
    private boolean fabricIngredients = true;
    private boolean trimPatternsOnly;
    private boolean convertLegacyIngredients = true;
    private boolean requireTrimPattern;
    private final Map<String, String> trimPatternsByTemplate = new TreeMap<>();
    private final Map<String, Set<String>> populatedTagsByRecipe = new TreeMap<>();
    /** forge: item tags that neither the mods nor Forge define: empty on Forge too, unless another mod fills them. */
    private final Set<String> unfilled = new java.util.TreeSet<>();
    private final Set<String> commonItemTags = new java.util.TreeSet<>();
    private boolean usedConditions;

    /** Moves Forge conditions to Fabric API's resource conditions instead of reporting them; needs Fabric API. */
    OldRecipes fabricConditions(boolean on) {
        fabricConditions = on;
        return this;
    }

    /**
     * For mods whose own recipe types read ingredients with the game's codec (NeoForge since 1.20.2). Forge mods read
     * them with their own serializers, which expect the objects they were written as.
     */
    OldRecipes codecIngredients(boolean on) {
        codecIngredients = on;
        return this;
    }

    /** Whether Fabric API's own ingredients ("fabric:type") may stand in where the game's codec cannot say it. */
    OldRecipes fabricIngredients(boolean on) {
        fabricIngredients = on;
        return this;
    }

    /** Backfills 1.21.5's required smithing_trim pattern without rewriting already-modern ingredients. */
    OldRecipes trimPatternsOnly() {
        trimPatternsOnly = true;
        convertLegacyIngredients = false;
        requireTrimPattern = true;
        return this;
    }

    OldRecipes requireTrimPattern(boolean on) {
        requireTrimPattern = on;
        return this;
    }

    static boolean needsTrimPattern(String source, String target) {
        return source != null && Converter.compare(source, "1.21.5") < 0 && Converter.compare(target, "1.21.5") >= 0;
    }

    /** Whether any file's conditions now need Fabric API's resource conditions. */
    boolean usedConditions() {
        return usedConditions;
    }

    /** @param tags item tags that will exist besides the game's own, as "namespace:path" */
    OldRecipes(Set<String> tags) {
        this.tags = tags;
    }

    /** The item tags a data pack defines, by either folder name. */
    static void tags(Iterable<String> files, Set<String> into) {
        Pattern tag = Pattern.compile("data/([^/]+)/tags/items?/(.+)\\.json");
        for (String f : files) {
            Matcher m = tag.matcher(f);
            if (m.matches()) into.add(m.group(1) + ":" + m.group(2));
        }
    }

    void convert(Map<String, byte[]> files, Report report) {
        readTrimPatterns(files);
        int unchecked = 0;
        for (var e : files.entrySet()) {
            String name = e.getKey();
            if (OTHER.matcher(name).matches()) unchecked++;
            // loot_modifiers are read by Forge's LootModifierManager (tinkers8), biome_modifier by ForgeBiomes (biomes26).
            if (name.matches("data/[^/]+/forge/(?!biome_).*_modifier/.+\\.json")) problem("a Forge data file kind (" + name.split("/")[2] + ")");
            Matcher path = RECIPE.matcher(name);
            if (!path.matches()) continue;
            try {
                JsonObject recipe = Converter.json(e.getValue());
                collectCommonItemTags(recipe);
                if (recipe(recipe)) {
                    if (fabricConditions) {
                        Set<String> populated = requiredTags(recipe);
                        if (!populated.isEmpty()) {
                            addPopulatedTags(recipe, populated);
                            populatedTagsByRecipe.put(path.group(1) + ":" + path.group(2), populated);
                        }
                    }
                    e.setValue(Converter.bytes(recipe));
                }
            } catch (RuntimeException bad) { // malformed in any way
                problem("a recipe that cannot be read");
            }
        }
        for (var e : files.entrySet()) if (ADVANCEMENT.matcher(e.getKey()).matches()) advancement(e);
        bridgeCommonItemTags(files);
        problems.forEach((what, n) -> report.blockers.add(n + " data files use " + what + ", which nothing here reads"));
        if (!unfilled.isEmpty()) report.warnings.add("recipes use " + unfilled.size() + " forge: tags that neither the supplied mods nor Forge define; "
                + "common item tags may be filled by an installed mod's c: counterpart: " + String.join(", ", unfilled));
        if (unchecked > 0) report.warnings.add(unchecked + " advancement, loot table, worldgen or predicate files: the game's own parts were translated; parts of mods' own types were not checked");
    }

    private void readTrimPatterns(Map<String, byte[]> files) {
        for (var e : files.entrySet()) {
            Matcher m = TRIM_PATTERN.matcher(e.getKey());
            if (!m.matches()) continue;
            try {
                JsonObject pattern = Converter.json(e.getValue());
                String template = templateItem(pattern.get("template_item"));
                if (template != null) trimPatternsByTemplate.put(template, m.group(1) + ":" + m.group(2));
            } catch (RuntimeException ignored) {
                // Malformed trim patterns are left for the game's own data loader to report.
            }
        }
    }

    private void problem(String what) {
        problems.merge(what, 1, Integer::sum);
    }

    /** Older Forge recipes and newer NeoForge mods use forge: and c: names for the same common item tags. */
    private void collectCommonItemTags(JsonElement value) {
        if (value.isJsonArray()) {
            value.getAsJsonArray().forEach(this::collectCommonItemTags);
        } else if (value.isJsonObject()) {
            for (var field : value.getAsJsonObject().entrySet()) {
                if (field.getKey().equals("tag") && field.getValue().isJsonPrimitive()
                        && field.getValue().getAsJsonPrimitive().isString()) {
                    String tag = field.getValue().getAsString();
                    if (commonItemTag(tag)) commonItemTags.add(tag.substring("forge:".length()));
                } else {
                    collectCommonItemTags(field.getValue());
                }
            }
        }
    }

    private static boolean commonItemTag(String tag) {
        if (!tag.startsWith("forge:")) return false;
        String path = tag.substring("forge:".length());
        for (String prefix : Set.of("ingots/", "nuggets/", "dusts/", "plates/", "gears/", "rods/",
                "gems/", "ores/", "raw_materials/", "storage_blocks/", "blocks/", "wires/")) {
            if (path.startsWith(prefix) && path.length() > prefix.length()) return true;
        }
        return false;
    }

    private void bridgeCommonItemTags(Map<String, byte[]> files) {
        for (String path : commonItemTags) {
            String name = "data/forge/tags/item/" + path + ".json";
            if (files.containsKey(name) || files.containsKey("data/forge/tags/items/" + path + ".json")) continue;
            JsonObject optional = new JsonObject();
            optional.addProperty("id", "#c:" + path);
            optional.addProperty("required", false);
            JsonArray values = new JsonArray();
            values.add(optional);
            JsonObject alias = new JsonObject();
            alias.addProperty("replace", false);
            alias.add("values", values);
            files.put(name, Converter.bytes(alias));
        }
    }

    private void advancement(Map.Entry<String, byte[]> e) {
        JsonObject a;
        try {
            a = Converter.json(e.getValue());
        } catch (RuntimeException bad) { // malformed; passed on as before, and the game reports it
            return;
        }
        if (a.has("conditions")) {
            if (!fabricConditions) {
                problem("Forge conditions");
                return;
            }
            ForgeDataConditions.wrapTop(a);
            usedConditions = true;
        }
        if (fabricConditions) {
            Set<String> populated = new java.util.TreeSet<>();
            JsonObject rewards = a.has("rewards") && a.get("rewards").isJsonObject() ? a.getAsJsonObject("rewards") : null;
            JsonArray unlocked = rewards != null && rewards.has("recipes") && rewards.get("recipes").isJsonArray()
                    ? rewards.getAsJsonArray("recipes") : new JsonArray();
            for (JsonElement recipe : unlocked) {
                Set<String> tags = populatedTagsByRecipe.get(recipe.getAsString());
                if (tags != null) populated.addAll(tags);
            }
            if (!populated.isEmpty()) addPopulatedTags(a, populated);
        }
        e.setValue(Converter.bytes(a));
    }

    /** Returns whether the recipe was changed. */
    private boolean recipe(JsonObject r) {
        String type = r.has("type") ? r.get("type").getAsString() : "";
        if (trimPatternsOnly && !type.equals("minecraft:smithing_trim")) return false;
        boolean changed = false;
        boolean wrappedTopLevel = false;
        if (r.has("conditions")) {
            if (fabricConditions) {
                ForgeDataConditions.wrapRecipe(r);
                usedConditions = changed = wrappedTopLevel = true;
            } else {
                problem("Forge conditions");
            }
        }
        type = r.has("type") ? r.get("type").getAsString() : "";
        if (fabricConditions && type.equals("forge:conditional")) {
            for (JsonElement entry : r.getAsJsonArray("recipes")) {
                JsonObject inner = entry.getAsJsonObject().getAsJsonObject("recipe");
                if (!wrappedTopLevel && inner.has("conditions")) problem("Forge conditions inside forge:conditional");
                else recipe(inner);
            }
            if (!wrappedTopLevel) ForgeDataConditions.guardConditional(r);
            usedConditions = true;
            return true;
        }
        if (type.startsWith("forge:")) problem("the recipe type " + type);
        changed |= dyedColors(r);
        String kind = type.substring(type.indexOf(':') + 1);
        if (type.contains(":") && !type.startsWith("minecraft:")) return (codecIngredients && plainIngredients(r, kind)) | changed; // read by the mod's own code
        switch (kind) {
            case "crafting_shaped" -> {
                JsonObject key = r.getAsJsonObject("key");
                for (String k : Set.copyOf(key.keySet())) ingredient(key, k);
                result(r);
            }
            case "crafting_shapeless" -> {
                JsonArray out = new JsonArray();
                for (JsonElement i : r.getAsJsonArray("ingredients")) out.add(ingredient(i));
                r.add("ingredients", out);
                result(r);
            }
            case "smithing_transform" -> {
                for (String part : Set.of("template", "base", "addition")) if (r.has(part)) ingredient(r, part);
                result(r);
            }
            case "smithing_trim" -> {
                if (convertLegacyIngredients) {
                    for (String part : Set.of("template", "base", "addition")) if (r.has(part)) ingredient(r, part);
                }
                if (requireTrimPattern && !r.has("pattern")) {
                    String pattern = trimPattern(r.get("template"));
                    if (pattern == null) problem("a smithing_trim recipe whose pattern cannot be inferred");
                    else r.addProperty("pattern", pattern);
                }
            }
            case "stonecutting" -> {
                ingredient(r, "ingredient");
                result(r);
            }
            default -> {
                if (COOKING.contains(kind)) {
                    ingredient(r, "ingredient");
                    result(r);
                } else if (!kind.startsWith("crafting_special_") && !kind.equals("crafting_decorated_pot")) {
                    problem("the recipe type " + type);
                }
            }
        }
        return true;
    }

    /** Empty item tags make the 26.4 ingredient codec fail; a data pack may populate the tag later. */
    private Set<String> requiredTags(JsonObject recipe) {
        Set<String> tags = new java.util.TreeSet<>();
        collectRecipeTags(recipe, tags);
        return tags;
    }

    private static void addPopulatedTags(JsonObject file, Set<String> tags) {
        JsonArray conditions = new JsonArray();
        JsonElement existing = file.get(ForgeDataConditions.FABRIC_KEY);
        if (existing != null) {
            if (existing.isJsonArray()) conditions.addAll(existing.getAsJsonArray());
            else if (existing.isJsonObject()) conditions.add(existing);
        }
        JsonObject populated = new JsonObject();
        populated.addProperty("condition", "fabric:tags_populated");
        JsonArray values = new JsonArray();
        tags.forEach(values::add);
        populated.add("values", values);
        if (!conditions.contains(populated)) conditions.add(populated);
        file.add(ForgeDataConditions.FABRIC_KEY, conditions);
    }

    private static void collectRecipeTags(JsonObject recipe, Set<String> tags) {
        JsonElement ingredient = recipe.get("ingredient");
        if (ingredient != null) collectIngredientTag(ingredient, tags);
        JsonElement ingredients = recipe.get("ingredients");
        if (ingredients != null) {
            if (ingredients.isJsonArray()) ingredients.getAsJsonArray().forEach(one -> collectIngredientTag(one, tags));
            else collectIngredientTag(ingredients, tags);
        }
        JsonElement key = recipe.get("key");
        if (key != null && key.isJsonObject()) key.getAsJsonObject().entrySet().forEach(e -> collectIngredientTag(e.getValue(), tags));
        JsonElement sequence = recipe.get("sequence");
        if (sequence != null && sequence.isJsonArray()) {
            for (JsonElement step : sequence.getAsJsonArray()) if (step.isJsonObject()) collectRecipeTags(step.getAsJsonObject(), tags);
        }
    }

    private static void collectIngredientTag(JsonElement ingredient, Set<String> tags) {
        if (ingredient.isJsonPrimitive() && ingredient.getAsJsonPrimitive().isString()) {
            String value = ingredient.getAsString();
            if (value.startsWith("#")) tags.add(value.substring(1));
        } else if (ingredient.isJsonArray() && ingredient.getAsJsonArray().size() == 1) {
            collectIngredientTag(ingredient.getAsJsonArray().get(0), tags);
        }
    }

    private String trimPattern(JsonElement template) {
        String item = templateItem(template);
        if (item == null) return null;
        String mapped = trimPatternsByTemplate.get(item);
        if (mapped != null) return mapped;
        String prefix = "minecraft:";
        String suffix = "_armor_trim_smithing_template";
        if (item.startsWith(prefix) && item.endsWith(suffix)) {
            return prefix + item.substring(prefix.length(), item.length() - suffix.length());
        }
        return null;
    }

    private static String templateItem(JsonElement value) {
        if (value == null || value.isJsonNull()) return null;
        if (value.isJsonPrimitive()) return value.getAsString();
        if (!value.isJsonObject()) return null;
        JsonObject object = value.getAsJsonObject();
        JsonElement item = object.get("item");
        return item != null && item.isJsonPrimitive() ? item.getAsString() : null;
    }

    /**
     * A mod's own recipe type that reads its ingredients with the game's codec: plain ones take the game's new form.
     * In the usual ingredient fields, at any depth (a sequenced recipe has its own ingredients), both items and tags;
     * elsewhere item objects are flattened, and the common custom-codec fields in INGREDIENT_FIELDS are converted as
     * ingredients. Other tag objects (such as a fluid's tag) and results are left alone.
     */
    private boolean plainIngredients(JsonObject r, String kind) {
        // Custom smithing codecs may supply the base themselves. These slot names also occur in
        // unrelated fluid and metadata objects, so only treat them as ingredients on the recipe itself.
        boolean smithing = r.has("template") && (r.has("base") || r.has("addition"))
                && (kind.equals("smithing") || kind.startsWith("smithing_") || kind.endsWith("_smithing"));
        boolean changed = false;
        for (var e : r.entrySet()) {
            String field = e.getKey();
            if (field.equals("result") || field.equals("results")) continue;
            JsonElement now = switch (field) {
                case "ingredient" -> plainIngredient(e.getValue());
                case "ingredients" -> plainIngredientsList(e.getValue());
                case "materials" -> r.has("type") && r.get("type").getAsString().equals("tacz:gun_smith_table_crafting")
                        ? gunSmithMaterials(e.getValue()) : plain(e.getValue());
                case "key" -> e.getValue().isJsonObject() ? keys(e.getValue().getAsJsonObject()) : plainIngredient(e.getValue());
                case "charge", "shulker" -> plainIngredient(e.getValue());
                case "template", "base", "addition" -> smithing ? plainIngredient(e.getValue()) : plain(e.getValue());
                default -> plain(e.getValue());
            };
            if (!now.equals(e.getValue())) {
                e.setValue(now);
                changed = true;
            }
        }
        return changed;
    }

    /** TaCZ's counted materials use the game ingredient codec inside each entry's item field. */
    private JsonElement gunSmithMaterials(JsonElement old) {
        if (!old.isJsonArray()) return old;
        JsonArray out = new JsonArray();
        for (JsonElement entry : old.getAsJsonArray()) {
            if (!entry.isJsonObject()) { out.add(entry); continue; }
            JsonObject material = entry.getAsJsonObject().deepCopy();
            if (material.has("item")) material.add("item", plainIngredient(material.get("item")));
            out.add(material);
        }
        return out;
    }

    private JsonElement keys(JsonObject key) {
        JsonObject out = new JsonObject();
        for (var e : key.entrySet()) out.add(e.getKey(), plainIngredient(e.getValue()));
        return out;
    }

    /** An "ingredients" list: each entry is one ingredient, though that one may be a list of alternatives. */
    private JsonElement plainIngredientsList(JsonElement old) {
        if (!old.isJsonArray()) return plainIngredient(old);
        JsonArray out = new JsonArray();
        for (JsonElement e : old.getAsJsonArray()) out.add(plainIngredient(e));
        return out;
    }

    /**
     * NeoForge 1.21.1 accepts "children" and "ingredients" for the same list of alternatives. The fluid codec
     * shares the compound id, so unwrap only plain item choices and leave amounts and typed fluid children alone.
     */
    private JsonElement neoItemCompound(JsonObject object) {
        if (object.size() != 2 || !object.has("type") || !object.get("type").isJsonPrimitive()
                || !object.get("type").getAsString().equals("neoforge:compound")) return null;
        JsonElement choices = object.has("children") ? object.get("children") : object.get("ingredients");
        if (choices == null || !choices.isJsonArray() || choices.getAsJsonArray().size() == 0) return null;
        for (JsonElement choice : choices.getAsJsonArray()) {
            if (!choice.isJsonObject()) return null;
            JsonObject child = choice.getAsJsonObject();
            JsonElement id = child.has("item") ? child.get("item") : child.get("tag");
            if (child.size() != 1 || id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) return null;
        }
        return plainIngredient(choices);
    }

    /** One ingredient: {"item": x} as "x", {"tag": t} as "#t", a list of alternatives, and NeoForge's block_tag. */
    private JsonElement plainIngredient(JsonElement old) {
        if (old.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : old.getAsJsonArray()) out.add(plainIngredient(e));
            if (out.size() == 1) return out.get(0);
            boolean custom = false;
            for (JsonElement e : out) {
                if (e.isJsonObject() || e.isJsonPrimitive() && e.getAsString().startsWith("#")) {
                    custom = true;
                    break;
                }
            }
            if (!custom) return out;
            // client27: the game's lists hold items only; Fabric's "any of" takes each tag as an ingredient.
            if (fabricIngredients) {
                JsonObject any = new JsonObject();
                any.addProperty("fabric:type", "fabric:any");
                any.add("ingredients", out);
                return any;
            }
            problem("an ingredient that mixes tags and items");
            return out;
        }
        if (!old.isJsonObject()) return old;
        JsonObject o = old.getAsJsonObject();
        JsonElement compound = neoItemCompound(o);
        if (compound != null) return compound;
        if (o.size() == 1 && o.has("item") && o.get("item").isJsonPrimitive()) return o.get("item");
        if (o.size() == 1 && o.has("tag") && o.get("tag").isJsonPrimitive()) {
            return new com.google.gson.JsonPrimitive("#" + o.get("tag").getAsString());
        }
        if (fabricIngredients && o.has("type") && o.get("type").isJsonPrimitive() && o.get("type").getAsString().equals("neoforge:block_tag")) {
            JsonObject out = new JsonObject();
            out.addProperty("fabric:type", "neoforge:block_tag");
            for (var e : o.entrySet()) if (!e.getKey().equals("type")) out.add(e.getKey(), e.getValue());
            return out;
        }
        return plain(o);
    }

    /** {"item": x} as "x" anywhere, and ingredients in the fields that hold them; results stay. */
    private JsonElement plain(JsonElement old) {
        if (old.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : old.getAsJsonArray()) out.add(plain(e));
            return out;
        }
        if (!old.isJsonObject()) return old;
        JsonObject o = old.getAsJsonObject();
        if (o.size() == 1 && o.has("item") && o.get("item").isJsonPrimitive()) return o.get("item");
        JsonObject out = new JsonObject();
        for (var e : o.entrySet()) {
            String k = e.getKey();
            JsonElement now;
            if (k.equals("result") || k.equals("results")) now = e.getValue();
            else if (INGREDIENT_FIELDS.contains(k)) {
                if (k.equals("ingredients")) now = plainIngredientsList(e.getValue());
                else if (k.equals("key") && e.getValue().isJsonObject()) now = keys(e.getValue().getAsJsonObject());
                else now = plainIngredient(e.getValue());
            }
            else now = plain(e.getValue());
            out.add(k, now);
        }
        return out;
    }
    /** minecraft:dyed_color was {rgb, show_in_tooltip} and is the number. */
    private static boolean dyedColors(JsonElement e) {
        boolean changed = false;
        if (e.isJsonArray()) {
            for (JsonElement c : e.getAsJsonArray()) changed |= dyedColors(c);
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            JsonElement dyed = o.get("minecraft:dyed_color");
            if (dyed != null && dyed.isJsonObject() && dyed.getAsJsonObject().has("rgb")) {
                o.add("minecraft:dyed_color", dyed.getAsJsonObject().get("rgb"));
                changed = true;
            }
            for (var c : o.entrySet()) changed |= dyedColors(c.getValue());
        }
        return changed;
    }

    private void ingredient(JsonObject holder, String key) {
        holder.add(key, ingredient(holder.get(key)));
    }

    /** Forge ingredient types the Forge layer reads (ForgeIngredients); mods' own types are registered by the mods. */
    private static final Set<String> FORGE_INGREDIENTS = Set.of("forge:difference", "forge:compound", "forge:nbt", "forge:intersection");

    private JsonElement ingredient(JsonElement old) {
        if (codecIngredients && old.isJsonObject()) {
            JsonElement compound = neoItemCompound(old.getAsJsonObject());
            if (compound != null) return compound;
        }
        // Forge's custom ingredients become Fabric API custom ingredients ("fabric:type") read by the Forge layer,
        // which reads their contents in the old form; a list holding any of them is Forge's compound ingredient.
        if (fabricConditions && old.isJsonArray()) {
            for (JsonElement e : old.getAsJsonArray()) {
                if (e.isJsonObject() && custom(e.getAsJsonObject())) {
                    JsonObject compound = new JsonObject();
                    compound.addProperty("fabric:type", "forge:compound");
                    compound.add("values", old);
                    return compound;
                }
            }
        }
        if (fabricConditions && old.isJsonObject() && custom(old.getAsJsonObject())) {
            JsonObject o = old.getAsJsonObject().deepCopy();
            String type = o.remove("type").getAsString();
            if (type.startsWith("forge:") && !FORGE_INGREDIENTS.contains(type)) problem("the ingredient type " + type);
            JsonObject out = new JsonObject();
            out.addProperty("fabric:type", type);
            o.entrySet().forEach(e -> out.add(e.getKey(), e.getValue()));
            return out;
        }
        if (old.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : old.getAsJsonArray()) out.add(ingredient(e));
            if (out.size() == 1) return out.get(0);
            for (JsonElement e : out) {
                if (e.isJsonPrimitive() && e.getAsString().startsWith("#")) {
                    // client27: the game's lists hold items only; Fabric's "any of" takes each tag as an ingredient.
                    if (fabricConditions) {
                        JsonObject any = new JsonObject();
                        any.addProperty("fabric:type", "fabric:any");
                        any.add("ingredients", out);
                        return any;
                    }
                    problem("an ingredient that mixes tags and items");
                    break;
                }
            }
            return out;
        }
        JsonObject o = old.getAsJsonObject();
        if (o.size() != 1 || !(o.has("item") || o.has("tag"))) {
            problem(o.has("type") ? "the ingredient type " + o.get("type").getAsString() : "an ingredient with extra data");
            return new com.google.gson.JsonPrimitive("minecraft:barrier");
        }
        if (o.has("item")) return o.get("item");
        String tag = o.get("tag").getAsString();
        if (tag.startsWith("forge:") && !tags.contains(tag) && !provided(tag)) unfilled.add(tag);
        return new com.google.gson.JsonPrimitive("#" + tag);
    }

    /** Whether UniversalCraft ships this forge: item tag, as every one Forge itself defines. */
    private static boolean provided(String tag) {
        return OldRecipes.class.getResource("/data/forge/tags/item/" + tag.substring("forge:".length()) + ".json") != null;
    }

    private static boolean custom(JsonObject o) {
        return o.has("type") && !o.get("type").getAsString().equals("minecraft:item");
    }

    private void result(JsonObject r) {
        JsonElement old = r.get("result");
        JsonObject out = new JsonObject();
        if (old.isJsonPrimitive()) {
            out.add("id", old);
            if (r.has("count")) out.add("count", r.remove("count"));
        } else {
            JsonObject o = old.getAsJsonObject();
            if (o.has("id")) return; // the form since 1.20.5
            for (String k : o.keySet()) if (!k.equals("item") && !k.equals("count")) problem("a recipe result with '" + k + "'");
            out.add("id", o.get("item"));
            if (o.has("count")) out.add("count", o.get("count"));
        }
        r.add("result", out);
    }
}
