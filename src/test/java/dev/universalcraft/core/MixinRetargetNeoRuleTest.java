package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NeoForge patches the types of some game fields (such as {@code ParticleEngine.providers}). A getter accessor for such
 * a field should still be replaced by a field read when an explicit {@code get} rule covers the exact field and type.
 */
class MixinRetargetNeoRuleTest {
    @TempDir
    Path cache;

    private Game fakeGame(String version, String target, String field, String desc, boolean named) throws Exception {
        return fakeGame(version, target, field, desc, named, Opcodes.ACC_PRIVATE);
    }

    private Game fakeGame(String version, String target, String field, String desc, boolean named, int flags) throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, target, null, "java/lang/Object", null);
        if (field != null) w.visitField(flags, field, desc, null, null).visitEnd();
        w.visitEnd();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(cache.resolve(version + "-client.jar")))) {
            zip.putNextEntry(new ZipEntry(target + ".class"));
            zip.write(w.toByteArray());
        }
        Files.writeString(cache.resolve(version + ".json"), named
                ? "{\"downloads\":{\"client\":{}}}"
                : "{\"downloads\":{\"client\":{},\"client_mappings\":{}}}");
        if (!named) {
            Files.writeString(cache.resolve(version + "-intermediary.tiny"),
                    "tiny\t2\t0\tofficial\tintermediary\nc\t" + target + "\t" + target + "\n");
        }
        return new Game(version, cache);
    }

    private static byte[] accessorMixin(String target, String name, String field, String desc) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, name, null, "java/lang/Object", null);
        var mx = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var values = mx.visitArray("value");
        values.visit(null, org.objectweb.asm.Type.getObjectType(target));
        values.visitEnd();
        mx.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getField", "()" + desc, null, null);
        var acc = m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false);
        acc.visit("value", field);
        acc.visitEnd();
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] caller(String accessor, String desc) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Caller", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "call", "(Ljava/lang/Object;)" + desc, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitTypeInsn(Opcodes.CHECKCAST, accessor);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, accessor, "getField", "()" + desc, true);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void neoforgeAccessorWithPatchedTypeUsesGetRule() throws Exception {
        String target = "net/minecraft/client/particle/ParticleEngine";
        String accessor = "mod/mixin/ParticleEngineAccessor";
        Game before = fakeGame("1.21.1", target, "providers", "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;", false);
        Game after = fakeGame("26.4", target, null, null, true);
        Rules rules = Rules.of("get " + target + ".providers:Ljava/util/Map; Client31Frames.mapRenderer");
        MixinGames games = new MixinGames(before, after, new Remapper() { });
        Universe now = new Universe(List.of(after.classes));

        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put(accessor + ".class", accessorMixin(target, accessor, "providers", "Ljava/util/Map;"));
        files.put("mod/Caller.class", caller(accessor, "Ljava/util/Map;"));

        Report report = new Report();
        new MixinRetarget(games, rules, now, true, report).apply(files, Set.of(accessor));

        ClassNode accNode = new ClassNode();
        new ClassReader(files.get(accessor + ".class")).accept(accNode, 0);
        assertTrue(accNode.methods.isEmpty(), "accessor method should be removed");

        ClassNode callerNode = new ClassNode();
        new ClassReader(files.get("mod/Caller.class")).accept(callerNode, 0);
        List<String> gets = new ArrayList<>();
        List<String> casts = new ArrayList<>();
        for (MethodNode mn : callerNode.methods) {
            for (AbstractInsnNode i : mn.instructions) {
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD) gets.add(f.owner + "." + f.name + ":" + f.desc);
                if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST) casts.add(t.desc);
            }
        }
        assertEquals(List.of(target + ".providers:Ljava/util/Map;"), gets);
        assertEquals(List.of(target), casts);
    }

    private static byte[] staticAccessorMixin(String target, String name, String field, String desc) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, name, null, "java/lang/Object", null);
        var mx = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var values = mx.visitArray("value");
        values.visit(null, org.objectweb.asm.Type.getObjectType(target));
        values.visitEnd();
        mx.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getField", "()" + desc, null, null);
        var acc = m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false);
        acc.visit("value", field);
        acc.visitEnd();
        m.visitCode();
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] staticCaller(String accessor, String desc) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/CallerStatic", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "call", "()" + desc, null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, accessor, "getField", "()" + desc, true);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void neoforgeStaticAccessorUsesGetRule() throws Exception {
        String target = "com/mojang/blaze3d/systems/RenderSystem";
        String accessor = "mod/mixin/RenderSystemAccessor";
        String desc = "[Lorg/joml/Vector3f;";
        Game before = fakeGame("1.21.1", target, "shaderLightDirections", desc, false, Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC);
        Game after = fakeGame("26.4", target, null, null, true);
        Rules rules = Rules.of("get " + target + ".shaderLightDirections:" + desc + " Client31Frames.mapRenderer");
        MixinGames games = new MixinGames(before, after, new Remapper() { });
        Universe now = new Universe(List.of(after.classes));

        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put(accessor + ".class", staticAccessorMixin(target, accessor, "shaderLightDirections", desc));
        files.put("mod/CallerStatic.class", staticCaller(accessor, desc));

        Report report = new Report();
        new MixinRetarget(games, rules, now, true, report).apply(files, Set.of(accessor));

        ClassNode accNode = new ClassNode();
        new ClassReader(files.get(accessor + ".class")).accept(accNode, 0);
        assertTrue(accNode.methods.isEmpty(), "static accessor method should be removed");

        ClassNode callerNode = new ClassNode();
        new ClassReader(files.get("mod/CallerStatic.class")).accept(callerNode, 0);
        List<String> gets = new ArrayList<>();
        for (MethodNode mn : callerNode.methods) {
            for (AbstractInsnNode i : mn.instructions) {
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC) gets.add(f.owner + "." + f.name + ":" + f.desc);
            }
        }
        assertEquals(List.of(target + ".shaderLightDirections:" + desc), gets);
    }

    private static byte[] emptyClass(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void neoforgeShimAccessorUsesGetRule() throws Exception {
        String old = "net/minecraft/client/renderer/entity/ItemRenderer";
        String shim = "dev/universalcraft/shim/ClientItemRenderer";
        String accessor = "mod/mixin/ItemRendererAccessor";
        String desc = "Lnet/minecraft/client/renderer/texture/TextureManager;";
        Game before = fakeGame("1.21.1", old, "textureManager", desc, false);
        Game after = fakeGame("26.4", "net/minecraft/Dummy", null, null, true);
        Rules rules = Rules.of("get " + shim + ".textureManager:" + desc + " Client31Frames.mapRenderer");
        MixinGames games = new MixinGames(before, after, new Remapper() {
            @Override public String map(String name) { return name.equals(old) ? shim : name; }
        });
        Universe now = new Universe(List.of(Map.of(shim, ClassInfo.read(emptyClass(shim)))));

        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put(accessor + ".class", accessorMixin(shim, accessor, "textureManager", desc));
        files.put("mod/Caller.class", caller(accessor, desc));

        Report report = new Report();
        new MixinRetarget(games, rules, now, true, report).apply(files, Set.of(accessor));

        ClassNode accNode = new ClassNode();
        new ClassReader(files.get(accessor + ".class")).accept(accNode, 0);
        assertTrue(accNode.methods.isEmpty(), "accessor method should be removed");

        ClassNode callerNode = new ClassNode();
        new ClassReader(files.get("mod/Caller.class")).accept(callerNode, 0);
        List<String> gets = new ArrayList<>();
        for (MethodNode mn : callerNode.methods) {
            for (AbstractInsnNode i : mn.instructions) {
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD) gets.add(f.owner + "." + f.name + ":" + f.desc);
            }
        }
        assertEquals(List.of(shim + ".textureManager:" + desc), gets);

        Report kept = new Report();
        new MixinVerifier(after, now, games, false, kept).verify(accNode);
        assertTrue(kept.ok(), kept.toString());

        ClassNode stillAdds = new ClassNode();
        new ClassReader(accessorMixin(shim, accessor, "textureManager", desc)).accept(stillAdds, 0);
        Report blocked = new Report();
        new MixinVerifier(after, now, games, false, blocked).verify(stillAdds);
        assertFalse(blocked.ok(), "an accessor that still adds something to a stand-in is blocked");
    }
}
