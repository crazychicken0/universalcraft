package dev.universalcraft.core;

import com.mojang.authlib.GameProfile;
import dev.universalcraft.shim.OldGameProfile;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Subclasses of authlib's final GameProfile record are moved onto OldGameProfile and converted where needed. */
class GameProfilesTest {
    private static final String SUB = "example/CustomProfile";
    private static final String SUB2 = "example/SubCustomProfile";
    private static final String USER = "example/ProfileUser";
    private static final String GP = GameProfiles.PROFILE;
    private static final String GPD = GameProfiles.PROFILE_DESC;

    @Test
    void reparentsSubclassesAndConvertsArgumentsReturnsFieldsArraysAndCasts() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put(SUB + ".class", customProfile());
        files.put(SUB2 + ".class", subCustomProfile());
        files.put(USER + ".class", profileUser());

        Set<String> subclasses = GameProfiles.reparent(List.of(files));
        assertEquals(Set.of(SUB, SUB2), subclasses);
        assertEquals(GameProfiles.SHIM, ClassInfo.read(files.get(SUB + ".class")).superName);
        assertEquals(SUB, ClassInfo.read(files.get(SUB2 + ".class")).superName);

        Report report = new Report();
        GameProfiles.adaptUses(List.of(files), subclasses, report);
        assertTrue(report.warnings.isEmpty(), () -> "unexpected warnings: " + report.warnings);

        // Make sure a direct `new GameProfile(...)` is left alone while subclass calls go through OldGameProfile.
        String subText = new String(files.get(SUB + ".class"), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertTrue(subText.contains(GameProfiles.SHIM));

        ClassLoader loader = new MemoryLoader(files);
        Class<?> user = loader.loadClass(USER.replace('/', '.'));
        UUID base = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID owner = UUID.fromString("00000000-0000-0000-0000-000000000002");

        Method callWithArgs = user.getMethod("passWithTrailing", UUID.class, String.class, UUID.class, long.class);
        GameProfile passed = (GameProfile) callWithArgs.invoke(null, base, "Base", owner, 42L);
        assertEquals(owner, passed.id());
        assertEquals("Owner", passed.name());

        Method ret = user.getMethod("returnSub", UUID.class, String.class, UUID.class);
        GameProfile returned = (GameProfile) ret.invoke(null, base, "Base", owner);
        assertEquals(owner, returned.id());

        Method field = user.getMethod("storeField", UUID.class, String.class, UUID.class);
        GameProfile stored = (GameProfile) field.invoke(null, base, "Base", owner);
        assertEquals(owner, stored.id());

        Method arr = user.getMethod("storeArray", UUID.class, String.class, UUID.class);
        GameProfile arrayed = (GameProfile) arr.invoke(null, base, "Base", owner);
        assertEquals(owner, arrayed.id());

        Method cast = user.getMethod("castSub", UUID.class, String.class, UUID.class);
        GameProfile casted = (GameProfile) cast.invoke(null, base, "Base", null);
        assertEquals(base, casted.id());
        assertEquals("Base", casted.name());

        // Transitive subclass keeps overriding methods and still converts to GameProfile.
        Method trans = user.getMethod("returnTransitive", UUID.class, String.class, UUID.class);
        GameProfile sub2 = (GameProfile) trans.invoke(null, base, "Base", owner);
        assertEquals(owner, sub2.id());
        assertEquals("SubOwner", sub2.name());

        assertFalse(OldGameProfile.class.isAssignableFrom(GameProfile.class));
    }

    /** class CustomProfile extends GameProfile with an owner override, delegating to super when owner is null. */
    private static byte[] customProfile() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, SUB, null, GP, null);
        w.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "owner", "Ljava/util/UUID;", null, null).visitEnd();

        MethodVisitor init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 1);
        init.visitVarInsn(Opcodes.ALOAD, 2);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, GP, "<init>", "(Ljava/util/UUID;Ljava/lang/String;)V", false);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 3);
        init.visitFieldInsn(Opcodes.PUTFIELD, SUB, "owner", "Ljava/util/UUID;");
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();

        MethodVisitor getId = w.visitMethod(Opcodes.ACC_PUBLIC, "getId", "()Ljava/util/UUID;", null, null);
        getId.visitCode();
        getId.visitVarInsn(Opcodes.ALOAD, 0);
        getId.visitFieldInsn(Opcodes.GETFIELD, SUB, "owner", "Ljava/util/UUID;");
        var nullId = new org.objectweb.asm.Label();
        getId.visitJumpInsn(Opcodes.IFNULL, nullId);
        getId.visitVarInsn(Opcodes.ALOAD, 0);
        getId.visitFieldInsn(Opcodes.GETFIELD, SUB, "owner", "Ljava/util/UUID;");
        getId.visitInsn(Opcodes.ARETURN);
        getId.visitLabel(nullId);
        getId.visitVarInsn(Opcodes.ALOAD, 0);
        getId.visitMethodInsn(Opcodes.INVOKESPECIAL, GP, "getId", "()Ljava/util/UUID;", false);
        getId.visitInsn(Opcodes.ARETURN);
        getId.visitMaxs(0, 0);
        getId.visitEnd();

        MethodVisitor getName = w.visitMethod(Opcodes.ACC_PUBLIC, "getName", "()Ljava/lang/String;", null, null);
        getName.visitCode();
        getName.visitVarInsn(Opcodes.ALOAD, 0);
        getName.visitFieldInsn(Opcodes.GETFIELD, SUB, "owner", "Ljava/util/UUID;");
        var nullName = new org.objectweb.asm.Label();
        getName.visitJumpInsn(Opcodes.IFNULL, nullName);
        getName.visitLdcInsn("Owner");
        getName.visitInsn(Opcodes.ARETURN);
        getName.visitLabel(nullName);
        getName.visitVarInsn(Opcodes.ALOAD, 0);
        getName.visitMethodInsn(Opcodes.INVOKESPECIAL, GP, "getName", "()Ljava/lang/String;", false);
        getName.visitInsn(Opcodes.ARETURN);
        getName.visitMaxs(0, 0);
        getName.visitEnd();

        w.visitEnd();
        return w.toByteArray();
    }

    /** class SubCustomProfile extends CustomProfile overriding getName(). */
    private static byte[] subCustomProfile() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, SUB2, null, SUB, null);
        MethodVisitor init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 1);
        init.visitVarInsn(Opcodes.ALOAD, 2);
        init.visitVarInsn(Opcodes.ALOAD, 3);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, SUB, "<init>", "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();

        MethodVisitor getName = w.visitMethod(Opcodes.ACC_PUBLIC, "getName", "()Ljava/lang/String;", null, null);
        getName.visitCode();
        getName.visitLdcInsn("SubOwner");
        getName.visitInsn(Opcodes.ARETURN);
        getName.visitMaxs(0, 0);
        getName.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** Exercises call arguments (with a trailing long), return, static field, array store and checkcast. */
    private static byte[] profileUser() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, USER, null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "saved", GPD, null, null).visitEnd();

        MethodVisitor take = w.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "take", "(" + GPD + "J)" + GPD, null, null);
        take.visitCode();
        take.visitVarInsn(Opcodes.ALOAD, 0);
        take.visitInsn(Opcodes.ARETURN);
        take.visitMaxs(0, 0);
        take.visitEnd();

        MethodVisitor pass = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "passWithTrailing",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;J)" + GPD, null, null);
        pass.visitCode();
        newSub(pass, SUB);
        pass.visitVarInsn(Opcodes.LLOAD, 3);
        pass.visitMethodInsn(Opcodes.INVOKESTATIC, USER, "take", "(" + GPD + "J)" + GPD, false);
        pass.visitInsn(Opcodes.ARETURN);
        pass.visitMaxs(0, 0);
        pass.visitEnd();

        MethodVisitor ret = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "returnSub",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)" + GPD, null, null);
        ret.visitCode();
        newSub(ret, SUB);
        ret.visitInsn(Opcodes.ARETURN);
        ret.visitMaxs(0, 0);
        ret.visitEnd();

        MethodVisitor field = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "storeField",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)" + GPD, null, null);
        field.visitCode();
        newSub(field, SUB);
        field.visitFieldInsn(Opcodes.PUTSTATIC, USER, "saved", GPD);
        field.visitFieldInsn(Opcodes.GETSTATIC, USER, "saved", GPD);
        field.visitInsn(Opcodes.ARETURN);
        field.visitMaxs(0, 0);
        field.visitEnd();

        MethodVisitor arr = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "storeArray",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)" + GPD, null, null);
        arr.visitCode();
        arr.visitInsn(Opcodes.ICONST_1);
        arr.visitTypeInsn(Opcodes.ANEWARRAY, GP);
        arr.visitInsn(Opcodes.DUP);
        arr.visitInsn(Opcodes.ICONST_0);
        newSub(arr, SUB);
        arr.visitInsn(Opcodes.AASTORE);
        arr.visitInsn(Opcodes.ICONST_0);
        arr.visitInsn(Opcodes.AALOAD);
        arr.visitInsn(Opcodes.ARETURN);
        arr.visitMaxs(0, 0);
        arr.visitEnd();

        MethodVisitor cast = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "castSub",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)" + GPD, null, null);
        cast.visitCode();
        newSub(cast, SUB);
        cast.visitTypeInsn(Opcodes.CHECKCAST, GP);
        cast.visitInsn(Opcodes.ARETURN);
        cast.visitMaxs(0, 0);
        cast.visitEnd();

        MethodVisitor trans = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "returnTransitive",
                "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)" + GPD, null, null);
        trans.visitCode();
        newSub(trans, SUB2);
        trans.visitInsn(Opcodes.ARETURN);
        trans.visitMaxs(0, 0);
        trans.visitEnd();

        w.visitEnd();
        return w.toByteArray();
    }

    private static void newSub(MethodVisitor mv, String type) {
        mv.visitTypeInsn(Opcodes.NEW, type);
        mv.visitInsn(Opcodes.DUP);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, type, "<init>", "(Ljava/util/UUID;Ljava/lang/String;Ljava/util/UUID;)V", false);
    }

    private static final class MemoryLoader extends ClassLoader {
        private final Map<String, byte[]> files;

        MemoryLoader(Map<String, byte[]> files) {
            super(GameProfilesTest.class.getClassLoader());
            this.files = files;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] data = files.get(name.replace('.', '/') + ".class");
            if (data == null) throw new ClassNotFoundException(name);
            return defineClass(name, data, 0, data.length);
        }
    }
}
