package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class OldRecipesTest {
    private static final String PATH = "data/mymod/recipe/cooking/soup.json";
    private static final String SOUP = "{\"type\":\"mymod:cooking\",\"ingredients\":[{\"item\":\"mymod:rice\"},{\"tag\":\"forge:crops\"}]}";

    private static String ingredients(boolean codec) {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, SOUP.getBytes(StandardCharsets.UTF_8));
        new OldRecipes(new TreeSet<>()).codecIngredients(codec).convert(files, new Report());
        return Converter.json(files.get(PATH)).get("ingredients").toString();
    }

    /** Alternatives in a list, and an ingredient in a field of the mod's own; a fluid's tag and the result stay. */
    @Test
    void ingredientsInsideListsAndOtherFields() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"mymod:thing\",\"ingredients\":[[{\"item\":\"a:b\"},{\"item\":\"a:c\"}]],"
                + "\"function\":[{\"from\":{\"item\":\"a:d\"}}],\"fluid\":{\"tag\":\"c:water\"},\"result\":{\"item\":\"a:e\"}}")
                .getBytes(StandardCharsets.UTF_8));
        new OldRecipes(new TreeSet<>()).codecIngredients(true).convert(files, new Report());
        assertEquals("{\"type\":\"mymod:thing\",\"ingredients\":[[\"a:b\",\"a:c\"]],\"function\":[{\"from\":\"a:d\"}],"
                + "\"fluid\":{\"tag\":\"c:water\"},\"result\":{\"item\":\"a:e\"}}", Converter.json(files.get(PATH)).toString());
    }

    @Test
    void gunSmithCountedMaterialsConvertIngredientsWithoutTouchingOtherRecipes() {
        Map<String, byte[]> files = new HashMap<>();
        String source = """
                {"type":"tacz:gun_smith_table_crafting","materials":[
                  {"item":{"tag":"c:rods/wooden"},"count":8},
                  {"item":{"item":"minecraft:iron_ingot"},"count":1}],
                 "result":{"item":{"id":"minecraft:painting"}}}
                """;
        files.put(PATH, source.getBytes(StandardCharsets.UTF_8));
        String other = "data/example/recipe/other.json";
        files.put(other, source.replace("tacz:gun_smith_table_crafting", "example:other").getBytes(StandardCharsets.UTF_8));
        var original = Converter.json(files.get(PATH));
        new OldRecipes(new TreeSet<>()).codecIngredients(true).convert(files, new Report());
        var recipe = Converter.json(files.get(PATH));
        var materials = recipe.getAsJsonArray("materials");
        assertEquals("#c:rods/wooden", materials.get(0).getAsJsonObject().get("item").getAsString());
        assertEquals(8, materials.get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals("minecraft:iron_ingot", materials.get(1).getAsJsonObject().get("item").getAsString());
        assertEquals(original.get("result"), recipe.get("result"));
        assertEquals(original.get("materials").getAsJsonArray().get(0), Converter.json(files.get(other)).getAsJsonArray("materials").get(0));
    }

    @Test
    void customRecipeInputFieldsConvertTagIngredientsButKeepFluidTags() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"supplementaries:add_charges\","
                + "\"charge\":{\"tag\":\"supplementaries:ropes\"},"
                + "\"shulker\":{\"tag\":\"c:shulker_boxes\"},"
                + "\"fluid\":{\"tag\":\"c:water\"}}")
                .getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).convert(files, new Report());

        var recipe = Converter.json(files.get(PATH));
        assertEquals("#supplementaries:ropes", recipe.get("charge").getAsString());
        assertEquals("#c:shulker_boxes", recipe.get("shulker").getAsString());
        assertEquals("{\"tag\":\"c:water\"}", recipe.get("fluid").toString());
    }

    @Test
    void customSmithingCodecAcceptsATagAdditionAndAnImplicitBase() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, """
                {"type":"quark:smithing_rune","template":{"item":"quark:smithing_template_rune"},
                 "addition":{"tag":"c:dyes/yellow"},"color":{"color":"yellow"}}
                """.getBytes(StandardCharsets.UTF_8));
        var report = new Report();
        new OldRecipes(new TreeSet<>()).codecIngredients(true).requireTrimPattern(true).convert(files, report);

        var recipe = Converter.json(files.get(PATH));
        assertEquals("quark:smithing_template_rune", recipe.get("template").getAsString());
        assertEquals("#c:dyes/yellow", recipe.get("addition").getAsString());
        assertEquals("yellow", recipe.getAsJsonObject("color").get("color").getAsString());
        assertFalse(recipe.has("base"));
        assertFalse(recipe.has("pattern"));
        assertTrue(report.blockers.isEmpty(), report.blockers.toString());
    }

    @Test
    void smithingSlotTagsAreScopedToCustomSmithingCodecInputs() {
        Map<String, byte[]> files = new HashMap<>();
        String source = """
                {"type":"example:etched_smithing","template":{"tag":"example:templates"},
                 "base":{"tag":"example:armor"},"addition":{"tag":"example:pigments"},
                 "fluid":{"addition":{"tag":"c:water"}},"result":{"item":"example:etched"}}
                """;
        files.put(PATH, source.getBytes(StandardCharsets.UTF_8));
        files.put("data/example/recipe/blend.json", source.replace("etched_smithing", "blending").getBytes(StandardCharsets.UTF_8));
        var original = Converter.json(files.get(PATH));
        new OldRecipes(new TreeSet<>()).convert(files, new Report());
        assertEquals(original, Converter.json(files.get(PATH)));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).convert(files, new Report());
        var recipe = Converter.json(files.get(PATH));
        assertEquals("#example:templates", recipe.get("template").getAsString());
        assertEquals("#example:armor", recipe.get("base").getAsString());
        assertEquals("#example:pigments", recipe.get("addition").getAsString());
        assertEquals(original.get("fluid"), recipe.get("fluid"));
        assertEquals(original.get("result"), recipe.get("result"));
        var blend = Converter.json(files.get("data/example/recipe/blend.json"));
        assertEquals(original.get("addition"), blend.get("addition"));
        assertEquals(original.get("base"), blend.get("base"));
    }

    @Test
    void neoCompoundItemUnwrapsWithoutChangingFluidInputsOrResults() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, """
                {"type":"create:mixing","ingredients":[
                  {"type":"neoforge:compound","ingredients":[{"item":"supplementaries:flax"}]},
                  {"type":"neoforge:single","amount":250,"fluid":"minecraft:water"},
                  {"type":"neoforge:compound","amount":100,"children":[{"type":"neoforge:tag","tag":"c:milk"}]},
                  {"type":"neoforge:compound","ingredients":[{"type":"neoforge:single","fluid":"minecraft:lava"}]}
                ],"results":[{"item":"example:cloth"}]}
                """.getBytes(StandardCharsets.UTF_8));
        var original = Converter.json(files.get(PATH));
        var report = new Report();
        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricConditions(true).convert(files, report);

        var recipe = Converter.json(files.get(PATH));
        var inputs = recipe.getAsJsonArray("ingredients");
        assertEquals("supplementaries:flax", inputs.get(0).getAsString());
        for (int i = 1; i < 4; i++) assertEquals(original.getAsJsonArray("ingredients").get(i), inputs.get(i));
        assertEquals(original.get("results"), recipe.get("results"));
        assertTrue(report.blockers.isEmpty(), report.blockers.toString());
    }

    @Test
    void neoCompoundChildrenRepresentOneSlotWithAlternatives() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, """
                {"type":"minecraft:crafting_shapeless","ingredients":[
                  {"type":"neoforge:compound","children":[{"item":"example:a"},{"item":"example:b"}]},
                  {"type":"neoforge:compound","ingredients":[{"item":"example:c"},{"tag":"c:dyes"}]}
                ],"result":{"id":"example:d"}}
                """.getBytes(StandardCharsets.UTF_8));
        var report = new Report();
        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricConditions(true).convert(files, report);

        var inputs = Converter.json(files.get(PATH)).getAsJsonArray("ingredients");
        assertEquals(2, inputs.size());
        assertEquals("[\"example:a\",\"example:b\"]", inputs.get(0).toString());
        var mixed = inputs.get(1).getAsJsonObject();
        assertEquals("fabric:any", mixed.get("fabric:type").getAsString());
        assertEquals("[\"example:c\",\"#c:dyes\"]", mixed.get("ingredients").toString());
        assertTrue(report.blockers.isEmpty(), report.blockers.toString());
    }

    @Test
    void nestedMixedAlternativesUseFabricAnyAndKeepResults() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"create:sequenced_assembly\",\"sequence\":[{"
                + "\"ingredients\":[[{\"item\":\"minecraft:iron_ingot\"},{\"tag\":\"c:nuggets/zinc\"}]],"
                + "\"results\":[{\"item\":\"create:precision_mechanism\"}]}]}").getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricIngredients(true).convert(files, new Report());

        var sequence = Converter.json(files.get(PATH)).getAsJsonObject().getAsJsonArray("sequence").get(0).getAsJsonObject();
        var any = sequence.getAsJsonArray("ingredients").get(0).getAsJsonObject();
        assertEquals("fabric:any", any.get("fabric:type").getAsString());
        assertEquals("minecraft:iron_ingot", any.getAsJsonArray("ingredients").get(0).getAsString());
        assertEquals("#c:nuggets/zinc", any.getAsJsonArray("ingredients").get(1).getAsString());
        assertEquals("create:precision_mechanism", sequence.getAsJsonArray("results").get(0).getAsJsonObject().get("item").getAsString());
    }

    @Test
    void neoforgeBlockTagUsesItsRegisteredFabricIngredientSerializer() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"create:mixing\",\"ingredients\":[{\"type\":\"neoforge:block_tag\","
                + "\"tag\":\"minecraft:convertable_to_mud\"}]}").getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricIngredients(true).convert(files, new Report());

        var ingredient = Converter.json(files.get(PATH)).getAsJsonObject().getAsJsonArray("ingredients").get(0).getAsJsonObject();
        assertEquals("neoforge:block_tag", ingredient.get("fabric:type").getAsString());
        assertEquals("minecraft:convertable_to_mud", ingredient.get("tag").getAsString());
    }

    @Test
    void smithingTrimConvertsIngredientsAndInfersModPatternFromTrimPatternData() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("data/example/trim_pattern/stripes.json", ("{\"template_item\":\"example:stripes_template\"}")
                .getBytes(StandardCharsets.UTF_8));
        files.put("data/example/recipe/trim.json", ("{\"type\":\"minecraft:smithing_trim\","
                + "\"template\":{\"item\":\"example:stripes_template\"},"
                + "\"base\":{\"tag\":\"minecraft:trimmable_armor\"},"
                + "\"addition\":{\"item\":\"minecraft:amethyst_shard\"}}")
                .getBytes(StandardCharsets.UTF_8));

        Report report = new Report();
        new OldRecipes(new TreeSet<>()).requireTrimPattern(true).convert(files, report);

        var recipe = Converter.json(files.get("data/example/recipe/trim.json"));
        assertEquals("example:stripes", recipe.get("pattern").getAsString());
        assertEquals("example:stripes_template", recipe.get("template").getAsString());
        assertEquals("#minecraft:trimmable_armor", recipe.get("base").getAsString());
        assertEquals("minecraft:amethyst_shard", recipe.get("addition").getAsString());
        assertFalse(recipe.has("result"));
        assertTrue(report.blockers.isEmpty(), report.blockers.toString());
    }

    @Test
    void smithingTrimInfersVanillaPatternFromTemplateNameWithoutRewritingModernIngredients() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("data/minecraft/recipe/coast_armor_trim_smithing_template.json", ("{\"type\":\"minecraft:smithing_trim\","
                + "\"template\":\"minecraft:coast_armor_trim_smithing_template\","
                + "\"base\":\"#minecraft:trimmable_armor\",\"addition\":\"minecraft:iron_ingot\"}")
                .getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).trimPatternsOnly().convert(files, new Report());

        var recipe = Converter.json(files.get("data/minecraft/recipe/coast_armor_trim_smithing_template.json"));
        assertEquals("minecraft:coast", recipe.get("pattern").getAsString());
        assertEquals("minecraft:coast_armor_trim_smithing_template", recipe.get("template").getAsString());
        assertEquals("#minecraft:trimmable_armor", recipe.get("base").getAsString());
        assertEquals("minecraft:iron_ingot", recipe.get("addition").getAsString());
    }

    @Test
    void fabricPackInfersSmithingTrimPatternForPre1215Source() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("data/example/trim_pattern/stripes.json", "{\"template_item\":\"example:stripes_template\"}".getBytes(StandardCharsets.UTF_8));
        files.put("data/example/recipe/trim.json", ("{\"type\":\"minecraft:smithing_trim\","
                + "\"template\":\"example:stripes_template\",\"base\":\"minecraft:iron_chestplate\","
                + "\"addition\":\"minecraft:amethyst_shard\"}")
                .getBytes(StandardCharsets.UTF_8));

        Report report = new Report();
        Converter.fabricTrimPatterns(files, "1.21.4", "26.4", report);

        assertEquals("example:stripes", Converter.json(files.get("data/example/recipe/trim.json")).get("pattern").getAsString());
        assertTrue(report.blockers.isEmpty(), () -> report.blockers.toString());
    }

    @Test
    void fabricPackInfersSmithingTrimPatternFor1201Source() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("data/example/trim_pattern/stripes.json", "{\"template_item\":\"example:stripes_template\"}".getBytes(StandardCharsets.UTF_8));
        files.put("data/example/recipe/trim.json", ("{\"type\":\"minecraft:smithing_trim\","
                + "\"template\":{\"item\":\"example:stripes_template\"},\"base\":{\"item\":\"minecraft:iron_chestplate\"},"
                + "\"addition\":{\"item\":\"minecraft:amethyst_shard\"}}")
                .getBytes(StandardCharsets.UTF_8));

        Report report = new Report();
        Converter.fabricTrimPatterns(files, "1.20.1", "26.4", report);

        assertEquals("example:stripes", Converter.json(files.get("data/example/recipe/trim.json")).get("pattern").getAsString());
        assertTrue(report.blockers.isEmpty(), () -> report.blockers.toString());
    }

    @Test
    void conditionWrappedVanillaRecipeStillConvertsItsIngredientsAndResult() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"minecraft:crafting_shapeless\",\"conditions\":[{\"type\":\"forge:true\"}],"
                + "\"ingredients\":[{\"item\":\"minecraft:gravel\"}],\"result\":{\"item\":\"minecraft:flint\"}}")
                .getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).fabricConditions(true).convert(files, new Report());

        var wrapped = Converter.json(files.get(PATH));
        assertEquals("forge:conditional", wrapped.get("type").getAsString());
        var recipe = wrapped.getAsJsonArray("recipes").get(0).getAsJsonObject().getAsJsonObject("recipe");
        assertEquals("minecraft:gravel", recipe.getAsJsonArray("ingredients").get(0).getAsString());
        assertEquals("minecraft:flint", recipe.getAsJsonObject("result").get("id").getAsString());
    }

    @Test
    void emptyTagIngredientsAreGuardedByFabricResourceConditions() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"minecraft:crafting_shapeless\","
                + "\"fabric:load_conditions\":[{\"condition\":\"fabric:true\"}],"
                + "\"ingredients\":[{\"tag\":\"quark:revertable_chests\"}],"
                + "\"result\":{\"item\":\"minecraft:chest\"}}")
                .getBytes(StandardCharsets.UTF_8));
        String advancementPath = "data/mymod/advancement/chest_revert.json";
        files.put(advancementPath, "{\"rewards\":{\"recipes\":[\"mymod:cooking/soup\"]}}"
                .getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).fabricConditions(true).convert(files, new Report());

        var recipe = Converter.json(files.get(PATH));
        var conditions = recipe.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:true", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:tags_populated", conditions.get(1).getAsJsonObject().get("condition").getAsString());
        assertEquals("quark:revertable_chests", conditions.get(1).getAsJsonObject().getAsJsonArray("values").get(0).getAsString());
        var unlockConditions = Converter.json(files.get(advancementPath)).getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:tags_populated", unlockConditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("quark:revertable_chests", unlockConditions.get(0).getAsJsonObject().getAsJsonArray("values").get(0).getAsString());
    }

    /** A Forge mod's serializer parses its ingredients itself and needs the objects. */
    @Test
    void ownRecipeTypeKeepsIngredientObjects() {
        assertEquals("[{\"item\":\"mymod:rice\"},{\"tag\":\"forge:crops\"}]", ingredients(false));
    }

    @Test
    void codecIngredientsBecomeStrings() {
        assertEquals("[\"mymod:rice\",\"#forge:crops\"]", ingredients(true));
    }
}
