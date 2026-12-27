package dev.universalcraft.core;

import dev.universalcraft.shim.WorldNbt;
import dev.universalcraft.shim.WorldText;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rule forms, run by the JVM on small classes, and the shims that need no running game. */
class WorldRulesTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Stands in for a game class as it is now. */
    public static class Now {
        public double depth = 1.5;
        public double last;

        public String fall(double by, String why) {
            last = by;
            return why + by;
        }

        public int top() {
            return 319;
        }
    }

    private static final String NOW = Type.getInternalName(Now.class), MOD = "test/OldMod";

    private static Universe universe(byte[] mod) throws Exception {
        Map<String, ClassInfo> all = new HashMap<>();
        try (var in = Now.class.getResourceAsStream("WorldRulesTest$Now.class")) {
            ClassInfo now = ClassInfo.read(in.readAllBytes());
            all.put(now.name, now);
        }
        ClassInfo m = ClassInfo.read(mod);
        all.put(m.name, m);
        return new Universe(List.of(all));
    }

    /** A mod class extending Now with the given methods, translated and loaded. */
    private static Object make(String version, Consumer<ClassWriter> body, String... rules) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, MOD, null, NOW, null);
        method(w, "<init>", "()V", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, NOW, "<init>", "()V", false);
            m.visitInsn(Opcodes.RETURN);
        });
        body.accept(w);
        w.visitEnd();
        byte[] mod = w.toByteArray();
        Rules r = Rules.of(rules);
        r.source(version);
        byte[] out = r.members(mod, universe(mod));
        ClassLoader loader = new ClassLoader(WorldRulesTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) {
                return defineClass(name, out, 0, out.length);
            }
        };
        return loader.loadClass("test.OldMod").getConstructor().newInstance();
    }

    private static void method(ClassWriter w, String name, String desc, Consumer<MethodVisitor> code) {
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.visitCode();
        code.accept(m);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    private static Object run(Object mod, String name) throws Exception {
        return mod.getClass().getMethod(name).invoke(mod);
    }

    private static final String FALL = "adapt " + NOW + ".fall(FLjava/lang/String;)Ljava/lang/String; "
            + "fall(DLjava/lang/String;)Ljava/lang/String; up=WorldEntities.toDouble($0),$1 down=WorldEntities.toFloat($0),$1";

    @Test
    void anOldOverrideIsReachedAndItsSuperCallWorks() throws Exception {
        Object mod = make(null, w -> method(w, "fall", "(FLjava/lang/String;)Ljava/lang/String;", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitVarInsn(Opcodes.FLOAD, 1);
            m.visitInsn(Opcodes.FCONST_2);
            m.visitInsn(Opcodes.FMUL);
            m.visitVarInsn(Opcodes.ALOAD, 2);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, NOW, "fall", "(FLjava/lang/String;)Ljava/lang/String;", false);
            m.visitInsn(Opcodes.ARETURN);
        }), FALL);
        // The game calls the new method.
        assertEquals("fell 6.0", ((Now) mod).fall(3, "fell "));
        assertEquals(6, ((Now) mod).last);
    }

    @Test
    void anOldFieldTypeIsConvertedBothWays() throws Exception {
        Object mod = make(null, w -> method(w, "twice", "()F", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitFieldInsn(Opcodes.GETFIELD, NOW, "depth", "F");
            m.visitInsn(Opcodes.FCONST_2);
            m.visitInsn(Opcodes.FMUL);
            m.visitFieldInsn(Opcodes.PUTFIELD, NOW, "depth", "F");
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitFieldInsn(Opcodes.GETFIELD, NOW, "depth", "F");
            m.visitInsn(Opcodes.FRETURN);
        }), "field " + NOW + ".depth:F " + NOW + ".depth:D get=WorldEntities.toFloat put=WorldEntities.toDouble");
        assertEquals(3F, run(mod, "twice"));
        assertEquals(3.0, ((Now) mod).depth);
    }

    @Test
    void constructorsAndMethodReferencesAreReplaced() throws Exception {
        String id = "net/minecraft/resources/ResourceLocation", tag = "net/minecraft/nbt/CompoundTag";
        Object mod = make(null, w -> {
            method(w, "id", "()Ljava/lang/Object;", m -> {
                m.visitTypeInsn(Opcodes.NEW, id);
                m.visitInsn(Opcodes.DUP);
                m.visitLdcInsn("a");
                m.visitLdcInsn("b/c");
                m.visitMethodInsn(Opcodes.INVOKESPECIAL, id, "<init>", "(Ljava/lang/String;Ljava/lang/String;)V", false);
                m.visitInsn(Opcodes.ARETURN);
            });
            method(w, "getter", "()Ljava/util/function/Supplier;", m -> {
                m.visitTypeInsn(Opcodes.NEW, tag);
                m.visitInsn(Opcodes.DUP);
                m.visitMethodInsn(Opcodes.INVOKESPECIAL, tag, "<init>", "()V", false);
                m.visitInvokeDynamicInsn("get", "(L" + tag + ";)Ljava/util/function/Supplier;",
                        new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                                        + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false),
                        Type.getType("()Ljava/lang/Object;"), new Handle(Opcodes.H_INVOKEVIRTUAL, tag, "getAsString", "()Ljava/lang/String;", false),
                        Type.getType("()Ljava/lang/String;"));
                m.visitInsn(Opcodes.ARETURN);
            });
        }, "new " + id + "(Ljava/lang/String;Ljava/lang/String;)V WorldRegistries.newId",
                "call " + tag + ".getAsString()Ljava/lang/String; WorldNbt.getAsString");
        assertEquals("a:b/c", run(mod, "id").toString());
        assertEquals("{}", ((Supplier<?>) run(mod, "getter")).get());
    }

    @Test
    void aChangedMeaningIsConvertedOnlyForOldMods() throws Exception {
        Consumer<ClassWriter> body = w -> method(w, "top", "()I", m -> {
            m.visitIntInsn(Opcodes.SIPUSH, 256);
            m.visitInsn(Opcodes.IRETURN);
        });
        // An override in an old mod names the first height above the world; the game now asks for the highest inside it.
        String rule = "<1.21.2 call " + NOW + ".top()I WorldBlocks.maxY back=WorldBlocks.lastBelow";
        assertEquals(255, ((Now) make("1.21.1", body, rule)).top());
        assertEquals(256, ((Now) make("1.21.5", body, rule)).top());
        assertEquals(256, ((Now) make(null, body, rule)).top());
    }

    @Test
    void mistakesInRulesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Rules.of("call a.b()V WorldNbt.noSuchMethod"));
        assertThrows(IllegalArgumentException.class, () -> Rules.of("adapt a.b(I)V c(II)V up=$0"));
        assertThrows(IllegalArgumentException.class, () -> Rules.of("adapt a.b(I)I c(I)Z up=$0"));
    }

    @Test
    void nbtGettersKeepTheirOldDefaults() {
        CompoundTag t = new CompoundTag();
        assertEquals(0, WorldNbt.getInt(t, "x"));
        assertEquals("", WorldNbt.getString(t, "x"));
        assertFalse(WorldNbt.getBoolean(t, "x"));
        assertEquals(0, WorldNbt.getIntArray(t, "x").length);
        assertTrue(WorldNbt.getCompound(t, "x").isEmpty());
        assertFalse(t.contains("x"));
        t.putDouble("x", 2.9);
        assertEquals(2, WorldNbt.getInt(t, "x"));
        assertEquals("", WorldNbt.getString(t, "x"));
        assertTrue(WorldNbt.contains(t, "x", 99));
        assertTrue(WorldNbt.contains(t, "x", 6));
        assertFalse(WorldNbt.contains(t, "x", 3));
        assertEquals(6, WorldNbt.getTagType(t, "x"));
        CompoundTag inner = new CompoundTag();
        t.put("c", inner);
        assertSame(inner, WorldNbt.getCompound(t, "c"));
    }

    @Test
    void nbtListsAnswerOnlyForTheirType() {
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        l.add(DoubleTag.valueOf(1.5));
        t.put("l", l);
        assertSame(l, WorldNbt.getList(t, "l", Tag.TAG_DOUBLE));
        assertTrue(WorldNbt.getList(t, "l", Tag.TAG_STRING).isEmpty());
        assertEquals(1.5, WorldNbt.getDoubleAt(l, 0));
        assertEquals(0, WorldNbt.getDoubleAt(l, 7));
        assertEquals("a", WorldNbt.getAsString(StringTag.valueOf("a")));
        assertEquals("1b", WorldNbt.getAsString(ByteTag.valueOf((byte) 1)));
    }

    @Test
    void uuidsAreStoredAsBefore() {
        CompoundTag t = new CompoundTag();
        UUID id = new UUID(1L << 32 | 2, 3L << 32 | 4);
        assertFalse(WorldNbt.hasUuid(t, "u"));
        WorldNbt.putUuid(t, "u", id);
        assertTrue(WorldNbt.hasUuid(t, "u"));
        assertArrayEquals(new int[] {1, 2, 3, 4}, ((IntArrayTag) t.get("u")).getAsIntArray());
        assertEquals(id, WorldNbt.getUuid(t, "u"));
        assertThrows(NullPointerException.class, () -> WorldNbt.getUuid(t, "missing"));
    }

    @Test
    void clickEventsKeepTheirText() {
        ClickEvent url = WorldText.click(ClickEvent.Action.OPEN_URL, "https://example.org/x");
        assertEquals("https://example.org/x", WorldText.clickValue(url));
        assertEquals("/say hi", WorldText.clickValue(WorldText.click(ClickEvent.Action.RUN_COMMAND, "/say hi")));
        assertEquals("open_url", WorldText.clickActionName(WorldText.clickAction(url)));
    }
}
