package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.universalcraft.forge.ForgeEventBus;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers23: the bytecode check, the event bus and the data changes a 26.4 server start needed. */
class Tinkers23Test {
    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    /** A method that pops an empty stack, which the game's verifier refuses. */
    @Test
    void bytecodeCheckNamesTheMethod() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/Broken", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "broken", "()V", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        List<String> faults = new BytecodeCheck(new Universe(List.of())).check(List.of(w.toByteArray()));
        assertEquals(1, faults.size(), faults.toString());
        assertTrue(faults.get(0).contains("broken"), faults.get(0));
    }

    @Test
    void bytecodeCheckTreatsMixinThisAsItsMergedTarget() {
        String target = "net/minecraft/world/entity/projectile/arrow/AbstractArrow";
        String mixin = "example/AbstractArrowMixin";
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, mixin, null, "java/lang/Object", null);
        var annotation = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", true);
        var targets = annotation.visitArray("value");
        targets.visit(null, Type.getObjectType(target));
        targets.visitEnd();
        var m = w.visitMethod(Opcodes.ACC_PUBLIC, "onTouch", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "example/WorldEntities", "arrowInGround", "(L" + target + ";)Z", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 1);
        m.visitEnd();
        w.visitEnd();
        ClassInfo targetInfo = new ClassInfo(target, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        List<String> faults = new BytecodeCheck(new Universe(List.of(Map.of(target, targetInfo)))).check(List.of(w.toByteArray()));
        assertTrue(faults.isEmpty(), faults.toString());
    }

    public static class Ping extends Event {
    }

    static class Listening {
        final List<String> heard = new ArrayList<>();

        @SubscribeEvent
        void packagePrivate(Ping e) {
            heard.add("package");
        }

        @SubscribeEvent
        private void hidden(Ping e) {
            heard.add("private");
        }
    }

    /** Forge makes every @SubscribeEvent method public, so mods need not. */
    @Test
    void eventBusHearsMethodsThatAreNotPublic() {
        ForgeEventBus bus = new ForgeEventBus(null, true);
        Listening listening = new Listening();
        bus.register(listening);
        bus.post(new Ping());
        assertEquals(List.of("package", "private"), listening.heard.stream().sorted().toList());
    }

    private static Map<String, byte[]> data(String... namesAndTexts) {
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (int i = 0; i < namesAndTexts.length; i += 2) files.put(namesAndTexts[i], namesAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
        return files;
    }

    private static JsonElement read(Map<String, byte[]> files, String name) {
        return json(new String(files.get(name), StandardCharsets.UTF_8));
    }

    @Test
    void dataFor264() {
        String advancement = """
                {"criteria": {"has": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": "a:gone"}}},
                 "rewards": {"recipes": ["a:gone", "a:here"]}}""";
        String alternative = "{\"criteria\": {\"x\": {\"trigger\": \"minecraft:tick\"}}}";
        Map<String, byte[]> files = data(
                "data/a/recipe/here.json", "{\"type\": \"minecraft:smelting\"}",
                "data/a/advancement/one.json", advancement,
                "data/a/advancement/two.json", "{\"advancements\": [{\"conditions\": [{\"type\": \"forge:false\"}], \"advancement\": " + alternative
                        + "}, {\"conditions\": [{\"type\": \"forge:true\"}], \"advancement\": " + alternative + "}]}",
                "data/a/trim_material/tin.json", "{\"asset_name\": \"a_tin\", \"ingredient\": \"a:tin\"}",
                "data/a/tags/fluid/water.json", "{\"values\": [\"minecraft:water\", \"minecraft:flowing_water\"]}");
        T21Data.convert(files, "1.20.1", "26.4", null);

        var one = read(files, "data/a/advancement/one.json").getAsJsonObject();
        assertEquals(json("{\"trigger\": \"minecraft:impossible\"}"), one.getAsJsonObject("criteria").get("has"));
        assertEquals(json("[\"a:here\"]"), one.getAsJsonObject("rewards").get("recipes"));
        var two = read(files, "data/a/advancement/two.json").getAsJsonObject();
        assertEquals("forge:or", two.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("a:trim/a_tin", read(files, "data/a/trim_material/tin.json").getAsJsonObject().get("palette_id").getAsString());
        assertEquals(json("{\"values\": [\"minecraft:water\", \"minecraft:water\"]}"), read(files, "data/a/tags/fluid/water.json"));
    }

    @Test
    void spawnCountsFor263() {
        JsonElement out = WorldgenData.convert("data/a/worldgen/structure/s.json", json("""
                {"spawns": [{"type": "a:b", "weight": 1, "minCount": 2, "maxCount": 2}, {"type": "a:c", "weight": 1, "minCount": 2, "maxCount": 4}]}"""),
                "1.20.1", "26.3");
        assertEquals(json("""
                {"spawns": [{"type": "a:b", "weight": 1, "count": 2},
                 {"type": "a:c", "weight": 1, "count": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4}}]}"""), out);
    }

    /** A rules file without a final newline once ran its last rule into the next one appended. */
    @Test
    void everyRulesLineStandsAlone() throws Exception {
        for (String file : new String[] {"tinkers23.rules"}) {
            try (var in = new BufferedReader(new InputStreamReader(Rules.class.getResourceAsStream("/universalcraft/rules/" + file), StandardCharsets.UTF_8))) {
                in.lines().filter(l -> !l.startsWith("#")).forEach(l -> assertEquals(-1, l.indexOf('#'), l));
            }
        }
    }
}
