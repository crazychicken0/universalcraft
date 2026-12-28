package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Crafting recipes of 1.12.2 in today's format: ids and metadata become the flattened ids, ore dictionary names become
 * tags, and a result's metadata on an item that has no flattened form is kept in the stack's component.
 */
public final class LegacyRecipes {
    private static final int ANY = 32767;
    private static final String META = "universalcraft:legacy_meta";
    private static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak");
    /** Ids that only changed their name. */
    private static final Map<String, String> RENAMED = new HashMap<>();
    /** Ids whose metadata chose the item: the flattened ids by metadata, and the tag for "any". */
    private static final Map<String, List<String>> BY_META = new HashMap<>();
    private static final Map<String, String> ANY_OF = new HashMap<>();
    private static final Map<String, String> ORES = new HashMap<>();

    static {
        for (String pair : ("noteblock=note_block wooden_button=oak_button wooden_door=oak_door wooden_pressure_plate=oak_pressure_plate "
                + "fence=oak_fence fence_gate=oak_fence_gate trapdoor=oak_trapdoor snow_layer=snow reeds=sugar_cane web=cobweb "
                + "hardened_clay=terracotta melon_block=melon brick_block=bricks nether_brick=nether_bricks netherbrick=nether_brick "
                + "red_nether_brick=red_nether_bricks magma=magma_block slime=slime_block golden_rail=powered_rail waterlily=lily_pad "
                + "yellow_flower=dandelion deadbush=dead_bush end_bricks=end_stone_bricks quartz_ore=nether_quartz_ore sign=oak_sign "
                + "boat=oak_boat lit_pumpkin=jack_o_lantern speckled_melon=glistering_melon_slice melon=melon_slice "
                + "fireworks=firework_rocket record_13=music_disc_13 grass=grass_block silver_shulker_box=light_gray_shulker_box "
                + "silver_glazed_terracotta=light_gray_glazed_terracotta stone_stairs=cobblestone_stairs "
                + "mob_spawner=spawner skull=skeleton_skull").split(" ")) {
            String[] p = pair.split("=");
            RENAMED.put(p[0], p[1]);
        }
        colored("wool", "wool", "#minecraft:wool");
        colored("carpet", "carpet", "#minecraft:wool_carpets");
        colored("bed", "bed", "#minecraft:beds");
        colored("stained_hardened_clay", "terracotta", "#minecraft:terracotta");
        colored("stained_glass", "stained_glass", null);
        colored("stained_glass_pane", "stained_glass_pane", null);
        colored("concrete", "concrete", null);
        colored("concrete_powder", "concrete_powder", null);
        colored("shulker_box", "shulker_box", null);
        BY_META.put("banner", COLORS.reversed().stream().map(c -> c + "_banner").toList());
        BY_META.put("dye", List.of("ink_sac", "red_dye", "green_dye", "cocoa_beans", "lapis_lazuli", "purple_dye", "cyan_dye", "light_gray_dye",
                "gray_dye", "pink_dye", "lime_dye", "yellow_dye", "light_blue_dye", "magenta_dye", "orange_dye", "bone_meal"));
        wood("planks", "planks", "#minecraft:planks");
        wood("sapling", "sapling", "#minecraft:saplings");
        wood("wooden_slab", "slab", "#minecraft:wooden_slabs");
        four("log", "log", 0, "#minecraft:logs");
        four("leaves", "leaves", 0, "#minecraft:leaves");
        BY_META.put("log2", List.of("acacia_log", "dark_oak_log"));
        BY_META.put("leaves2", List.of("acacia_leaves", "dark_oak_leaves"));
        BY_META.put("stone", List.of("stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite"));
        BY_META.put("dirt", List.of("dirt", "coarse_dirt", "podzol"));
        BY_META.put("sand", List.of("sand", "red_sand"));
        BY_META.put("sponge", List.of("sponge", "wet_sponge"));
        BY_META.put("sandstone", List.of("sandstone", "chiseled_sandstone", "cut_sandstone"));
        BY_META.put("red_sandstone", List.of("red_sandstone", "chiseled_red_sandstone", "cut_red_sandstone"));
        BY_META.put("stonebrick", List.of("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"));
        BY_META.put("quartz_block", List.of("quartz_block", "chiseled_quartz_block", "quartz_pillar"));
        BY_META.put("prismarine", List.of("prismarine", "prismarine_bricks", "dark_prismarine"));
        BY_META.put("stone_slab", List.of("smooth_stone_slab", "sandstone_slab", "petrified_oak_slab", "cobblestone_slab", "brick_slab",
                "stone_brick_slab", "nether_brick_slab", "quartz_slab"));
        BY_META.put("cobblestone_wall", List.of("cobblestone_wall", "mossy_cobblestone_wall"));
        BY_META.put("fish", List.of("cod", "salmon", "tropical_fish", "pufferfish"));
        BY_META.put("cooked_fish", List.of("cooked_cod", "cooked_salmon"));
        BY_META.put("coal", List.of("coal", "charcoal"));
        BY_META.put("golden_apple", List.of("golden_apple", "enchanted_golden_apple"));
        BY_META.put("red_flower", List.of("poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip", "white_tulip",
                "pink_tulip", "oxeye_daisy"));
        BY_META.put("tallgrass", List.of("dead_bush", "short_grass", "fern"));
        ANY_OF.put("coal", "#minecraft:coals");
        ANY_OF.put("sand", "#minecraft:sand");
        for (String pair : ("logWood=#minecraft:logs plankWood=#minecraft:planks slabWood=#minecraft:wooden_slabs "
                + "stairWood=#minecraft:wooden_stairs stickWood=minecraft:stick treeSapling=#minecraft:saplings "
                + "treeLeaves=#minecraft:leaves ingotIron=#c:ingots/iron ingotGold=#c:ingots/gold gemDiamond=#c:gems/diamond "
                + "gemEmerald=#c:gems/emerald gemLapis=#c:gems/lapis gemQuartz=#c:gems/quartz dustRedstone=#c:dusts/redstone "
                + "dustGlowstone=#c:dusts/glowstone nuggetIron=#c:nuggets/iron nuggetGold=#c:nuggets/gold "
                + "blockIron=#c:storage_blocks/iron blockGold=#c:storage_blocks/gold blockGlass=#c:glass_blocks "
                + "blockGlassColorless=minecraft:glass paneGlass=#c:glass_panes cobblestone=#c:cobblestones stone=#c:stones "
                + "sand=#minecraft:sand gravel=#c:gravels string=#c:strings leather=#c:leathers feather=#c:feathers "
                + "slimeball=#c:slime_balls dye=#c:dyes").split(" ")) {
            String[] p = pair.split("=");
            ORES.put(p[0], p[1]);
        }
        for (String color : COLORS) {
            String camel = color.equals("light_blue") ? "LightBlue" : color.equals("light_gray") ? "LightGray"
                    : Character.toUpperCase(color.charAt(0)) + color.substring(1);
            ORES.put("dye" + camel, "#c:dyes/" + color);
        }
    }

    private static void colored(String old, String now, String any) {
        BY_META.put(old, COLORS.stream().map(c -> c + "_" + now).toList());
        if (any != null) ANY_OF.put(old, any);
    }

    private static void wood(String old, String now, String any) {
        BY_META.put(old, WOODS.stream().map(w -> w + "_" + now).toList());
        ANY_OF.put(old, any);
    }

    private static void four(String old, String now, int from, String any) {
        BY_META.put(old, WOODS.subList(from, from + 4).stream().map(w -> w + "_" + now).toList());
        ANY_OF.put(old, any);
    }

    private final Predicate<String> vanillaItem;
    /** What could not be translated, by file. */
    public final Map<String, String> problems = new LinkedHashMap<>();

    /** @param vanillaItem whether the game has an item of this path */
    public LegacyRecipes(Predicate<String> vanillaItem) {
        this.vanillaItem = vanillaItem;
    }

    /** {@code assets/<ns>/recipes/*.json} of the mod to {@code data/<ns>/recipe/*.json}. */
    public Map<String, byte[]> convert(Map<String, byte[]> files) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        files.forEach((path, bytes) -> {
            String[] part = path.split("/", 4);
            if (part.length < 4 || !part[0].equals("assets") || !part[2].equals("recipes") || !path.endsWith(".json")
                    || part[3].startsWith("_")) return;
            try {
                JsonObject recipe = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                out.put("data/" + part[1] + "/recipe/" + part[3], recipe(recipe).toString().getBytes(StandardCharsets.UTF_8));
            } catch (RuntimeException e) {
                problems.put(path, String.valueOf(e.getMessage()));
            }
        });
        return out;
    }

    JsonObject recipe(JsonObject old) {
        String type = old.has("type") ? old.get("type").getAsString() : "minecraft:crafting_shaped";
        type = type.substring(type.indexOf(':') + 1);
        JsonObject now = new JsonObject();
        switch (type) {
            case "crafting_shaped", "forge:ore_shaped", "ore_shaped" -> {
                now.addProperty("type", "minecraft:crafting_shaped");
                now.add("pattern", old.getAsJsonArray("pattern"));
                JsonObject key = new JsonObject();
                old.getAsJsonObject("key").entrySet().forEach(e -> key.add(e.getKey(), ingredient(e.getValue())));
                now.add("key", key);
            }
            case "crafting_shapeless", "ore_shapeless" -> {
                now.addProperty("type", "minecraft:crafting_shapeless");
                JsonArray ingredients = new JsonArray();
                old.getAsJsonArray("ingredients").forEach(i -> ingredients.add(ingredient(i)));
                now.add("ingredients", ingredients);
            }
            default -> throw new IllegalArgumentException("recipe type " + old.get("type").getAsString());
        }
        JsonObject result = old.getAsJsonObject("result");
        if (result.has("nbt")) throw new IllegalArgumentException("a result with NBT");
        JsonObject to = new JsonObject();
        int meta = result.has("data") ? result.get("data").getAsInt() : 0;
        String id = result.get("item").getAsString();
        String flat = flatten(id, meta);
        to.addProperty("id", flat);
        if (result.has("count")) to.addProperty("count", result.get("count").getAsInt());
        if (meta != 0 && !flat.startsWith("minecraft:")) {
            JsonObject components = new JsonObject();
            components.addProperty(META, meta);
            to.add("components", components);
        }
        now.add("result", to);
        return now;
    }

    /** A string, or a list of them: what today's ingredients are. */
    private JsonElement ingredient(JsonElement old) {
        if (old.isJsonArray()) {
            JsonArray any = new JsonArray();
            for (JsonElement one : old.getAsJsonArray()) {
                JsonElement converted = ingredient(one);
                // a list takes item ids only, so a tag among alternatives wins over them
                if (converted.getAsString().startsWith("#")) return converted;
                any.add(converted);
            }
            return any;
        }
        JsonObject o = old.getAsJsonObject();
        if (o.has("ore")) {
            String tag = ORES.get(o.get("ore").getAsString());
            if (tag == null) throw new IllegalArgumentException("ore dictionary name " + o.get("ore").getAsString());
            return new com.google.gson.JsonPrimitive(tag);
        }
        int meta = o.has("data") ? o.get("data").getAsInt() : 0;
        String id = o.get("item").getAsString();
        String path = id.substring(id.indexOf(':') + 1);
        if (meta == ANY && (id.indexOf(':') < 0 || id.startsWith("minecraft:")) && ANY_OF.containsKey(path)) {
            return new com.google.gson.JsonPrimitive(ANY_OF.get(path));
        }
        return new com.google.gson.JsonPrimitive(flatten(id, meta == ANY ? 0 : meta));
    }

    /** The id of today for an id and metadata of 1.12.2. A mod's own ids stay. */
    String flatten(String id, int meta) {
        int colon = id.indexOf(':');
        if (colon >= 0 && !id.startsWith("minecraft:")) return id;
        String path = id.substring(colon + 1);
        List<String> byMeta = BY_META.get(path);
        String now;
        if (byMeta != null) {
            if (meta < 0 || meta >= byMeta.size()) throw new IllegalArgumentException(id + " with metadata " + meta);
            now = byMeta.get(meta);
        } else {
            now = RENAMED.getOrDefault(path, path);
        }
        if (!vanillaItem.test(now)) throw new IllegalArgumentException("no item for " + id + " with metadata " + meta);
        return "minecraft:" + now;
    }
}
