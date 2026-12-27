package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreTest {
    @Test
    void tomlReadsWhatModsTomlUses() {
        Toml t = Toml.parse("""
                modLoader="javafml" # trailing
                [[mods]]
                modId = "a"
                displayName="C# mod"
                description='''
                two
                lines'''
                [[dependencies.a]]
                modId="minecraft"
                [[dependencies.a]]
                modId='neoforge'
                """);
        assertEquals("javafml", t.root().get("modLoader"));
        assertEquals("C# mod", t.tables("mods").get(0).get("displayName"));
        assertEquals("\ntwo\nlines", t.tables("mods").get(0).get("description"));
        assertEquals(List.of("minecraft", "neoforge"), t.tables("dependencies.a").stream().map(d -> d.get("modId")).toList());
    }

    @Test
    void versionsCompareNumerically() {
        assertTrue(Converter.compare("1.21.10", "1.21.9") > 0);
        assertTrue(Converter.compare("1.20.6", "1.21") < 0);
        assertEquals(0, Converter.compare("1.21", "1.21.0"));
    }

    @Test
    void dataFoldersBecomeSingular() {
        assertEquals("data/m/recipe/x.json", Converter.singularDataPath("data/m/recipes/x.json"));
        assertEquals("data/m/loot_table/blocks/x.json", Converter.singularDataPath("data/m/loot_tables/blocks/x.json"));
        assertEquals("data/m/tags/item/x.json", Converter.singularDataPath("data/m/tags/items/x.json"));
        assertEquals("data/m/tags/entity_type/x.json", Converter.singularDataPath("data/m/tags/entity_types/x.json"));
        assertEquals("data/m/tags/worldgen/biome/x.json", Converter.singularDataPath("data/m/tags/worldgen/biome/x.json"));
        assertEquals("data/m/items/x.json", Converter.singularDataPath("data/m/items/x.json"));
        assertEquals("assets/m/recipes/x.json", Converter.singularDataPath("assets/m/recipes/x.json"));
    }

    @Test
    void proguardIsInvertedWithObfuscatedDescriptors() {
        Names n = Names.proguard(List.of(
                "# comment",
                "net.a.Foo -> abc:",
                "    int[] count -> d",
                "    12:13:net.a.Bar make(int,net.a.Foo[],java.lang.String) -> a",
                "    void <init>() -> <init>",
                "net.a.Bar -> xyz:"));
        assertEquals("net/a/Foo", n.classes.get("abc"));
        assertEquals("count", n.fields.get("abc").get("d:[I"));
        assertEquals("make", n.methods.get("abc").get("a(I[Labc;Ljava/lang/String;)Lxyz;"));
    }

    @Test
    void membersAreMappedThroughSuperclasses() {
        ClassInfo base = new ClassInfo("Base", 1, "java/lang/Object", List.of());
        ClassInfo sub = new ClassInfo("Sub", 1, "Base", List.of());
        Names n = new Names();
        n.method("Base", "a()V", "renamed");
        var r = n.remapper(Map.of("Base", base, "Sub", sub)::get);
        assertEquals("renamed", r.mapMethodName("Sub", "a", "()V"));
        assertEquals("a", r.mapMethodName("Sub", "a", "(I)V"));
        assertEquals("<init>", r.mapMethodName("Sub", "<init>", "()V"));
    }

    private static byte[] type(String name, String superName, java.util.function.Consumer<org.objectweb.asm.ClassWriter> body) {
        var w = new org.objectweb.asm.ClassWriter(0);
        w.visit(65, 1, name, null, superName, null);
        body.accept(w);
        w.visitEnd();
        return w.toByteArray();
    }

    private static void method(org.objectweb.asm.ClassWriter w, String name, String desc) {
        w.visitMethod(1 | org.objectweb.asm.Opcodes.ACC_ABSTRACT, name, desc, null, null).visitEnd();
    }

    @Test
    void ownMembersMakeWayForReadableGameNames() {
        // Under intermediary names Mine.init() was the mod's own; class_1's method_1 is about to be called init().
        ClassInfo gameOld = new ClassInfo("net/minecraft/class_1", 1, "java/lang/Object", List.of());
        gameOld.methods.put("method_1()V", 1);
        ClassInfo gameNew = new ClassInfo("net/minecraft/Screen", 1, "java/lang/Object", List.of());
        gameNew.methods.put("init()V", 1);
        gameNew.methods.put("run()V", 1);
        byte[] mine = type("mod/Mine", "net/minecraft/class_1", w -> {
            method(w, "init", "()V");
            method(w, "method_1", "()V");
            method(w, "init", "(I)V");
        });
        byte[] user = type("mod/Sub", "mod/Mine", w -> method(w, "init", "()V"));
        Map<String, ClassInfo> own = Map.of("mod/Mine", ClassInfo.read(mine), "mod/Sub", ClassInfo.read(user));
        var bridge = new org.objectweb.asm.commons.SimpleRemapper(Map.of("net/minecraft/class_1", "net/minecraft/Screen",
                "net/minecraft/class_1.method_1()V", "init", "mod/Mine.method_1()V", "init"));
        Clashes c = new Clashes(own, List.of(mine, user), new Universe(List.of(own, Map.of(gameOld.name, gameOld))),
                new Universe(List.of(Map.of(gameNew.name, gameNew))), bridge);
        assertEquals(java.util.Set.of("uc$init()V", "method_1()V", "init(I)V"), ClassInfo.read(c.apply(mine)).methods.keySet());
        assertEquals(java.util.Set.of("uc$init()V"), ClassInfo.read(c.apply(user)).methods.keySet());
    }

    @Test
    void versionsAreFoundInRanges() {
        assertEquals(java.util.Set.of("26.1"), SourceVersion.mentioned(">=26.1-"));
        assertEquals(java.util.Set.of("1.21.10"), SourceVersion.mentioned("~1.21.10"));
        assertEquals(java.util.Set.of("26.1.2"), SourceVersion.mentioned("[\">1.26\",\"26.1.2\"]"));
        assertTrue(SourceVersion.mentioned("sodium-0.26.4").isEmpty());
    }

    @Test
    void renamesNeedAClearBestMatch() {
        var olds = Map.of("a/Old", java.util.Set.of("method eat", "method sleep", "const purr", "name Old"));
        var one = Map.of("b/New", java.util.Set.of("method eat", "method sleep", "const purr", "name New"),
                "b/Other", java.util.Set.of("method eat", "method fly", "name Other"));
        assertEquals("b/New", Renames.classes(olds, one).get("a/Old").to());
        var twins = Map.of("b/New", one.get("b/New"), "b/Twin", java.util.Set.of("method eat", "method sleep", "const purr", "name Twin"));
        assertTrue(Renames.classes(olds, twins).isEmpty());
    }

    @Test
    void nameRulesCoverOverridesAndCalls() {
        Rules rules = new Rules();
        rules.parse("name lib/Callback.onWorld()V onLevel".split(" "));
        ClassInfo lib = new ClassInfo("lib/Callback", 1537, "java/lang/Object", List.of());
        lib.methods.put("onLevel()V", 1025);
        byte[] mine = type("mod/Mine", "lib/Callback", w -> method(w, "onWorld", "()V"));
        ClassInfo info = ClassInfo.read(mine);
        byte[] out = rules.members(mine, new Universe(List.of(Map.of(info.name, info, lib.name, lib))));
        assertEquals(java.util.Set.of("onLevel()V"), ClassInfo.read(out).methods.keySet());
    }
}
