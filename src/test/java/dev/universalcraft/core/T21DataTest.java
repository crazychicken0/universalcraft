package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers21: 1.20.1 loot and advancement JSON in the target's shape. */
class T21DataTest {
    private static final String TABLE = """
            {"type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
             "entries": [{"type": "minecraft:item", "name": "minecraft:stone",
               "conditions": [{"condition": "minecraft:match_tool", "predicate": {"tag": "minecraft:pickaxes", "enchantments": [{"enchantment": "minecraft:silk_touch"}]}},
                              {"condition": "minecraft:block_state_property", "block": "minecraft:wheat", "properties": {"age": "7"}}],
               "functions": [{"function": "minecraft:looting_enchant", "count": 1}]}]}]}
            """;

    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    @Test
    void fabricResourceConditionsKeepTheirConditionKey() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("data/a/loot_table/test.json", "{\"fabric:load_conditions\":[{\"condition\":\"fabric:mod_loaded\",\"modid\":\"create\"}]}"
                .getBytes(StandardCharsets.UTF_8));

        T21Data.convert(files, "1.21.1", "26.4", null);

        JsonObject condition = JsonParser.parseString(new String(files.get("data/a/loot_table/test.json"), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("fabric:load_conditions").get(0).getAsJsonObject();
        assertEquals("fabric:mod_loaded", condition.get("condition").getAsString());
    }

    /** NeoForge's own tags, carried into a converted mod, name 1.21.1 ids that 26.4 renamed or split. */
    @Test
    void carriedNeoForgeTagsGetTheNamesOf264() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("data/c/tags/item/enchantables.json", "{\"values\": [\"#minecraft:enchantable/sword\", \"#minecraft:enchantable/bow\"]}".getBytes(StandardCharsets.UTF_8));
        files.put("data/c/tags/entity_type/boats.json", "{\"values\": [\"minecraft:boat\", \"minecraft:chest_boat\", {\"id\": \"#forge:boats\", \"required\": false}]}".getBytes(StandardCharsets.UTF_8));
        files.put("data/c/tags/fluid/water.json", "{\"values\": [\"minecraft:water\", \"minecraft:flowing_water\"]}".getBytes(StandardCharsets.UTF_8));
        files.put("data/c/tags/item/chains.json", "{\"values\": [\"minecraft:chain\"]}".getBytes(StandardCharsets.UTF_8));
        T21Data.convert(files, "1.21.1", "26.4", null);
        assertEquals(json("{\"values\": [\"#minecraft:swords\", \"#minecraft:enchantable/bow\"]}"),
                json(new String(files.get("data/c/tags/item/enchantables.json"), StandardCharsets.UTF_8)));
        JsonArray boats = json(new String(files.get("data/c/tags/entity_type/boats.json"), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("values");
        assertEquals(13, boats.size(), boats.toString());
        assertEquals("#minecraft:boat", boats.get(0).getAsString());
        assertEquals("minecraft:oak_chest_boat", boats.get(1).getAsString());
        assertEquals("#forge:boats", boats.get(12).getAsJsonObject().get("id").getAsString());
        String water = new String(files.get("data/c/tags/fluid/water.json"), StandardCharsets.UTF_8);
        assertTrue(water.contains("minecraft:water") && !water.contains("flowing_water"), water);
        assertEquals(json("{\"values\": [\"minecraft:iron_chain\"]}"),
                json(new String(files.get("data/c/tags/item/chains.json"), StandardCharsets.UTF_8)));
    }

    @Test
    void lootFor264() {
        assertEquals(json("""
                {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                 "entries": [{"type": "minecraft:item", "name": "minecraft:stone",
                   "condition": {"type": "minecraft:all_of", "terms": [
                     {"type": "minecraft:match_tool", "predicate": {"items": "#minecraft:pickaxes", "predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch"}]}}},
                     {"type": "minecraft:match_block", "blocks": "minecraft:wheat", "state": {"age": "7"}}]},
                   "modifier": {"type": "minecraft:enchanted_count_increase", "count": 1, "enchantment": "minecraft:looting"}}]}]}
                """), T21Data.translate("loot_table", json(TABLE), "1.20.1", "26.4"));
    }

    @Test
    void lootFor12110KeepsTheOldKeys() {
        String out = T21Data.translate("loot_table", json(TABLE), "1.20.1", "1.21.10").toString();
        assertTrue(out.contains("\"conditions\"") && out.contains("minecraft:block_state_property") && out.contains("\"items\":\"#minecraft:pickaxes\"")
                && out.contains("minecraft:enchanted_count_increase"), out);
    }

    /** The function's own "type" (a block entity type) must not replace the function's name, which is "type" from 26.3. */
    @Test
    void setLootTableKeepsItsName() {
        String old = "{\"function\": \"minecraft:set_loot_table\", \"name\": \"a:b\", \"type\": \"minecraft:chest\"}";
        assertEquals(json("{\"type\": \"minecraft:set_loot_table\", \"loot_table_id\": \"a:b\"}"),
                T21Data.translate("item_modifier", json(old), "1.20.1", "26.4"));
        assertEquals(json(old), T21Data.translate("item_modifier", json(old), "1.20.1", "1.21.10"));
    }

    /** breadth39: 1.20.1's set_attributes: a name and a uuid, the old operation names and attribute prefixes. */
    @Test
    void setAttributesGetIdsAndNewNames() {
        String old = """
                {"function": "minecraft:set_attributes", "modifiers": [
                  {"name": "Tough Boots", "attribute": "minecraft:generic.armor", "operation": "addition", "amount": 2, "slot": "feet"},
                  {"name": "x", "attribute": "minecraft:generic.attack_damage", "operation": "multiply_total", "amount": 1,
                   "id": "7107DE5E-7CE8-4030-940E-514C1F160890", "slot": ["mainhand", "offhand"]}]}""";
        assertEquals(json("""
                {"type": "minecraft:set_attributes", "modifiers": [
                  {"attribute": "minecraft:armor", "operation": "add_value", "amount": 2, "slot": "feet", "id": "universalcraft:tough_boots_1"},
                  {"attribute": "minecraft:attack_damage", "operation": "add_multiplied_total", "amount": 1,
                   "id": "universalcraft:7107de5e-7ce8-4030-940e-514c1f160890", "slot": ["mainhand", "offhand"]}]}
                """), T21Data.translate("item_modifier", json(old), "1.20.1", "26.4"));
    }

    @Test
    void modObjectsKeepWhatTheirOwnSerializerReads() {
        String out = T21Data.translate("loot_table", json("""
                {"pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "a:b", "functions": [
                  {"function": "a:f", "conditions": [{"condition": "a:c", "x": 1}]}]}]}]}
                """), "1.20.1", "26.4").toString();
        assertTrue(out.contains("\"type\":\"a:f\",\"conditions\":[{\"type\":\"a:c\",\"x\":1}]"), out);
    }

    @Test
    void entityPredicatesAndCriteria() {
        String out = T21Data.translate("advancement", json("""
                {"display": {"icon": {"item": "minecraft:stone"}, "background": "minecraft:textures/gui/a.png"}, "criteria": {
                  "a": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": "a:b"}},
                  "b": {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {"type": "minecraft:zombie"}}},
                  "c": {"trigger": "a:mine", "conditions": {"player": []}}}}
                """), "1.20.1", "26.4").toString();
        assertTrue(out.contains("\"id\":\"minecraft:stone\"") && out.contains("\"background\":\"minecraft:gui/a\"") && out.contains("\"recipes\":\"a:b\"")
                && out.contains("\"entity\":{\"type\":\"minecraft:entity_properties\",\"entity\":\"this\",\"predicate\":{\"minecraft:entity_type\":\"minecraft:zombie\"}}")
                && out.contains("\"a:mine\",\"conditions\":{\"player\":[]}"), out);
    }

    @Test
    void whatCannotBeTranslatedIsNamed() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        byte[] own = """
                {"criteria": {"a": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"type": "a:tool", "n": 1}]}}}}
                """.getBytes(StandardCharsets.UTF_8);
        // tinkers23: 26.4 has T23ItemPredicate to run a mod's own predicate; 1.21.10 does not.
        files.put("data/a/advancement/x.json", own);
        T21Data.convert(files, "1.20.1", "26.4", new Report());
        assertTrue(new String(files.get("data/a/advancement/x.json"), StandardCharsets.UTF_8).contains("universalcraft:forge_item"));
        files.put("data/a/advancement/x.json", own);
        Report report = new Report();
        T21Data.convert(files, "1.20.1", "1.21.10", report);
        assertTrue(report.blockers.stream().anyMatch(b -> b.contains("a:tool") && b.contains("data/a/advancement/x.json")), report.blockers.toString());
        assertTrue(new String(files.get("data/a/advancement/x.json"), StandardCharsets.UTF_8).contains(T21Data.REFUSED));
    }

    /** tinkers22: what Tinkers does not use. */
    @Test
    void theRestOfTheLootFormat() {
        String out = T21Data.translate("loot_table", json("""
                {"pools": [{"rolls": {"min": 1, "max": 3}, "entries": [{"type": "minecraft:tag", "name": "a:t", "expand": true},
                  {"type": "minecraft:loot_table", "name": "a:u", "conditions": [{"condition": "minecraft:reference", "name": "a:c"},
                    {"condition": "minecraft:value_check", "value": 2, "range": {"min": 1, "max": 3}},
                    {"condition": "minecraft:time_check", "value": {"min": 0}, "period": 24000}]}],
                  "functions": [{"function": "minecraft:reference", "name": "a:f"}]}]}
                """), "1.20.1", "26.4").toString();
        assertTrue(out.contains("\"rolls\":{\"type\":\"minecraft:uniform\",\"min\":1,\"max\":3}")
                && out.contains("\"items\":\"#a:t\"") && out.contains("\"value\":\"a:u\"")
                && out.contains("\"terms\":[\"a:c\"]") && out.contains("\"type\":\"minecraft:int_value_check\"")
                && out.contains("\"test\":{\"min\":1,\"max\":3}") && out.contains("\"clock\":\"minecraft:overworld\"")
                && out.contains("\"functions\":[\"a:f\"]"), out);
    }

    @Test
    void uniformLootProvidersGainATypeIn26_3AndKeepTheirBounds() {
        JsonElement old = json("{\"pools\":[{\"rolls\":{\"min\":1,\"max\":3},\"entries\":[]}]}");
        assertEquals(json("{\"pools\":[{\"rolls\":{\"type\":\"minecraft:uniform\",\"min\":1,\"max\":3},\"entries\":[]}]}"),
                T21Data.translate("loot_table", old, "1.20.1", "26.4"));
        assertEquals(json("{\"pools\":[{\"rolls\":{\"type\":\"minecraft:uniform\",\"min\":1,\"max\":3},\"entries\":[]}]}"),
                T21Data.translate("loot_table", old, "1.20.1", "26.3"));
    }

    @Test
    void lootingCountProviderGets26_3TypeAfterFunctionRename() {
        JsonElement old = json("{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"minecraft:stone\",\"functions\":[{\"function\":\"minecraft:looting_enchant\",\"count\":{\"min\":0,\"max\":2}}]}]}]}");
        JsonElement out = T21Data.translate("loot_table", old, "1.20.1", "26.4");
        assertTrue(out.toString().contains("\"type\":\"minecraft:enchanted_count_increase\",\"count\":{\"type\":\"minecraft:uniform\",\"min\":0,\"max\":2}"), out.toString());
    }

    @Test
    void copyComponentsMovesAdditionalTooltipToTooltipDisplayIn26_4() {
        JsonElement old = json("""
                {"pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"minecraft:stone","functions":[
                  {"function":"minecraft:copy_components","source":"block_entity","include":["minecraft:banner_patterns","minecraft:hide_additional_tooltip"]}]}]}]}
                """);
        JsonElement out = T21Data.translate("loot_table", old, "1.20.1", "26.4");
        assertEquals(json("""
                {"pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"minecraft:stone","modifier":[
                  {"type":"minecraft:copy_components","source":"block_entity","include":["minecraft:banner_patterns"]},
                  {"type":"minecraft:set_components","components":{"minecraft:tooltip_display":{"hidden_components":["minecraft:banner_patterns"]}}}]}]}]}
                """), out);
    }

    @Test
    void unsupportedNeoForgeAbilityConditionBecomesNeverTrueAndVillageMapUsesTag() {
        JsonElement out = T21Data.translate("loot_table", json("""
                {"pools":[{"rolls":1,"conditions":[{"condition":"neoforge:can_item_perform_ability","ability":"neoforge:mayfly"}],
                  "entries":[{"type":"minecraft:item","name":"minecraft:map","functions":[
                    {"function":"minecraft:exploration_map","destination":"minecraft:village"}]}]}]}
                """), "1.20.1", "26.4");
        assertTrue(out.toString().contains("\"type\":\"minecraft:any_of\",\"terms\":[]"), out.toString());
        assertTrue(out.toString().contains("\"destination\":\"#minecraft:village\""), out.toString());
    }

    /** tinkers24: since 26.3 one bad file stops the server, so it goes, and so does whatever names it. */
    @Test
    void untranslatableFilesAndTheirUsersAreLeftOut() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("data/a/predicate/bad.json", bytes("{\"condition\": \"a:c\", \"type\": \"a:other\"}"));
        files.put("data/a/loot_table/bad.json", bytes("{\"pools\": [{\"rolls\": 1, \"conditions\": [{\"condition\": \"a:c\", \"type\": \"a:other\"}], \"entries\": []}]}"));
        files.put("data/a/loot_table/user.json", bytes("{\"pools\": [{\"rolls\": 1, \"entries\": [{\"type\": \"minecraft:loot_table\", \"name\": \"a:bad\"}]}]}"));
        files.put("data/a/advancement/reward.json", bytes("{\"criteria\": {}, \"rewards\": {\"loot\": [\"a:user\"]}}"));
        files.put("data/a/advancement/child.json", bytes("{\"parent\": \"a:reward\", \"criteria\": {}}"));
        files.put("data/a/advancement/bad.json", bytes("{\"parent\": \"a:other\", \"note\": null, \"criteria\": {}}"));
        Report report = new Report();
        T21Data.convert(files, "1.20.1", "26.4", report);
        assertEquals(java.util.Set.of("data/a/advancement/bad.json"), files.keySet(), report.blockers.toString());
        String all = String.join("\n", report.blockers);
        for (String gone : new String[] {"predicate/bad", "loot_table/bad", "loot_table/user", "advancement/reward", "advancement/child"}) {
            assertTrue(all.contains("data/a/" + gone + ".json"), gone + ": " + all);
        }
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
