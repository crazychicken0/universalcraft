package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoCarryTest {
    private static byte[] type(String name, String parent) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, parent, null);
        w.visitEnd();
        return w.toByteArray();
    }

    private static NeoCarry carry() throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("META-INF/neoforge.mods.toml", "[[mods]]\nmodId=\"neoforge\"\nversion=\"21.1.268\"\n".getBytes(StandardCharsets.UTF_8));
        String p = "net/neoforged/neoforge/";
        files.put(p + "items/Stack.class", type(p + "items/Stack", p + "items/Base"));
        files.put(p + "items/Base.class", type(p + "items/Base", "java/lang/Object"));
        files.put(p + "event/Ticked.class", type(p + "event/Ticked", "net/neoforged/bus/api/Event"));
        files.put(p + "common/Ours.class", type(p + "common/Ours", "java/lang/Object"));
        files.put(p + "common/Ours$Inner.class", type(p + "common/Ours$Inner", "java/lang/Object"));
        files.put(p + "common/Ours$Extra.class", type(p + "common/Ours$Extra", "java/lang/Object"));
        files.put(p + "items/Unused.class", type(p + "items/Unused", "java/lang/Object"));
        files.put(p + "mixins/Accessor.class", type(p + "mixins/Accessor", "java/lang/Object"));
        files.put("data/neoforge/data_maps/item/furnace_fuels.json", new byte[0]);
        return new NeoCarry(files, Set.of(p + "common/Ours", p + "common/Ours$Inner")::contains);
    }

    @Test
    void onlyModsOfTheSameGameVersionSeeTheClasses() throws IOException {
        NeoCarry carry = carry();
        assertTrue(carry.appliesTo("1.21.1"));
        assertFalse(carry.appliesTo("1.21.10"));
        assertFalse(carry.appliesTo("1.20.1"));
        assertFalse(carry.appliesTo("1.21"));
        assertEquals("1.21", NeoCarry.gameOf("21.0.167"));
        assertEquals("1.21.10", NeoCarry.gameOf("21.10.1-beta"));
    }

    @Test
    void takesWhatIsNamedAndNothingTheLayerHas() throws IOException {
        NeoCarry carry = carry();
        String p = "net/neoforged/neoforge/";
        byte[] mod = type("example/Mod", p + "items/Stack");
        byte[] other = type("example/Other", p + "common/Ours$Inner");
        byte[] nested = type("example/Nested", p + "common/Ours$Extra");
        byte[] third = type("example/Third", p + "event/Ticked");
        Set<String> needed = carry.needed(List.of(mod, other, nested, third));
        assertEquals(Set.of(p + "items/Stack", p + "items/Base", p + "event/Ticked", p + "common/Ours$Extra"), needed);
        Map<String, byte[]> library = carry.library();
        assertTrue(library.containsKey(p + "items/Unused.class"));
        assertFalse(library.containsKey(p + "common/Ours.class"));
        assertFalse(library.containsKey(p + "common/Ours$Inner.class"));
        assertFalse(library.containsKey(p + "mixins/Accessor.class"));
        assertFalse(library.containsKey("META-INF/neoforge.mods.toml"));
        assertTrue(library.containsKey("data/neoforge/data_maps/item/furnace_fuels.json"));
        assertEquals(Map.of(p + "event/Ticked", "nothing fires this event"), carry.unwired(needed));
    }

    @Test
    void reportsLimitsOfCarriedDataMapsWithoutFlaggingTheRegistrationEvent() throws IOException {
        String prefix = "net/neoforged/neoforge/registries/datamaps/";
        var limits = carry().unwired(Set.of(prefix + "RegisterDataMapTypesEvent", prefix + "DataMapType",
                prefix + "DataMapType$Builder", prefix + "AdvancedDataMapType"));
        assertEquals(Set.of(prefix + "DataMapType", prefix + "AdvancedDataMapType"), limits.keySet());
        assertTrue(limits.get(prefix + "DataMapType").contains("client sync"));
    }
}
