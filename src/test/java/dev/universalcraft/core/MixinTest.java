package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uses two invented "games" of one class each, so nothing is downloaded. */
class MixinTest {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String SPONGE = "Lorg/spongepowered/asm/mixin/";

    @TempDir
    Path cache;

    // ---- selectors ----

    @Test
    void selectorsParse() {
        MixinSelector full = MixinSelector.parse("Lnet/a/B;name(I Lnet/a/C;)V");
        assertEquals(new MixinSelector("net/a/B", "name", "(ILnet/a/C;)V", 0, -1, null), full);
        assertEquals(full, MixinSelector.parse("net.a.B.name(ILnet/a/C;)V"));
        assertEquals(new MixinSelector(null, "name", null, 0, -1, null), MixinSelector.parse("name"));
        assertEquals("I", MixinSelector.parse("Lnet/a/B;count:I").desc());
        assertTrue(MixinSelector.parse("Lnet/a/B;count:I").isField());
        assertEquals("net/a/B", MixinSelector.parse("(I)Lnet/a/B;").newType());
        assertEquals("net/a/B", MixinSelector.parse("net/a/B").newType());
        assertTrue(MixinSelector.dynamic("/^tick/") && MixinSelector.dynamic("@MixinSquared:Handler"));
    }

    @Test
    void selectorQuantifiersSurvivePrinting() {
        assertEquals(Integer.MAX_VALUE, MixinSelector.parse("tick*").max());
        assertEquals(1, MixinSelector.parse("tick+").min());
        assertEquals(new MixinSelector(null, "tick", null, 2, 3, null), MixinSelector.parse("tick{2,3}"));
        for (String s : List.of("tick*", "tick+", "tick{2}", "tick{2,}", "tick{2,3}(I)V", "La/B;tick(I)V", "La/B;x:J", "tick->La/C;run()V")) {
            assertEquals(s, MixinSelector.parse(s).toString());
        }
    }

    // ---- handlers ----

    private static MixinHandlers.Plan plan(String old, String now, int captured, Set<Integer> used) {
        return MixinHandlers.plan(Type.getArgumentTypes(old), Type.getArgumentTypes(now), captured, null, used::contains);
    }

    @Test
    void argumentsAreOnlyMatchedWhenUnambiguous() {
        assertTrue(plan("(IJ)V", "(IJZ)V", 2, Set.of(0, 1)).unchanged());
        assertEquals(List.of("$1", "$0"), plan("(IJ)V", "(JI)V", 2, Set.of(0, 1)).sources());
        assertNull(plan("(II)V", "(I)V", 2, Set.of(0)), "either int may be the one that went");
        assertNull(plan("(IJ)V", "(J)V", 2, Set.of(0)), "the handler reads an argument that is gone");
        MixinHandlers.Plan unread = plan("(IJ)V", "(J)V", 2, Set.of(1));
        assertNull(unread.sources().get(0));
        assertEquals("$0", unread.sources().get(1));
    }

    @Test
    void forwardingHandlersPassTheRightValues() throws Exception {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "gen/Handler", null, "java/lang/Object", null);
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "h", "(ILjava/lang/String;" + CI + ")Ljava/lang/String;", null, null);
        h.visitVarInsn(Opcodes.ALOAD, 1);
        h.visitVarInsn(Opcodes.ILOAD, 0);
        h.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(I)Ljava/lang/String;", false);
        h.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat", "(Ljava/lang/String;)Ljava/lang/String;", false);
        h.visitInsn(Opcodes.ARETURN);
        h.visitMaxs(2, 3);
        AnnotationNode inject = new AnnotationNode(SPONGE + "injection/Inject;");
        h.visibleAnnotations = new java.util.ArrayList<>(List.of(inject));
        c.methods.add(h);

        Type[] now = Type.getArgumentTypes("(DLjava/lang/String;I)V");
        Mixins.Shape shape = Mixins.shape(h, inject, 0);
        MixinHandlers.Plan plan = MixinHandlers.plan(Type.getArgumentTypes("(ILjava/lang/String;)V"), now, 2, null, i -> MixinHandlers.uses(h, i));
        MethodNode w = MixinHandlers.forward(c, h, shape, plan, now, true, Rules.load());
        assertNotNull(w);
        assertEquals("(DLjava/lang/String;I" + CI + ")Ljava/lang/String;", w.desc);
        assertEquals(List.of(inject), w.visibleAnnotations);
        assertEquals(SPONGE + "Unique;", h.visibleAnnotations.get(0).desc);

        // The callback class is only named, never touched, so an empty stand-in lets the JVM verify and run this.
        ClassWriter out = new ClassWriter(0);
        c.accept(out);
        Map<String, byte[]> classes = Map.of("gen.Handler", out.toByteArray(), Type.getType(CI).getClassName(), empty(Type.getType(CI).getInternalName()));
        ClassLoader loader = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String n) throws ClassNotFoundException {
                byte[] b = classes.get(n);
                if (b == null) throw new ClassNotFoundException(n);
                return defineClass(n, b, 0, b.length);
            }
        };
        var run = java.util.Arrays.stream(loader.loadClass("gen.Handler").getDeclaredMethods()).filter(m -> m.getName().equals("h$uc")).findFirst().orElseThrow();
        assertEquals("x7", run.invoke(null, 1.5, "x", 7, null));
    }

    /** Dummies for arguments the new signature no longer gives need stack room the parameters do not show. */
    @Test
    void forwardingHandlersHaveRoomForDummies() throws Exception {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "gen/Dummies", null, "java/lang/Object", null);
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "h", "(DDD" + CI + ")V", null, null);
        h.visitInsn(Opcodes.RETURN);
        h.visitMaxs(0, 7);
        AnnotationNode inject = new AnnotationNode(SPONGE + "injection/Inject;");
        h.visibleAnnotations = new java.util.ArrayList<>(List.of(inject));
        c.methods.add(h);

        Type[] now = Type.getArgumentTypes("()V");
        MixinHandlers.Plan plan = MixinHandlers.plan(Type.getArgumentTypes("(DDD)V"), now, 3, null, i -> false);
        MethodNode w = MixinHandlers.forward(c, h, Mixins.shape(h, inject, 0), plan, now, false, Rules.load());
        assertNotNull(w);
        ClassWriter out = new ClassWriter(0);
        c.accept(out);
        Map<String, byte[]> classes = Map.of("gen.Dummies", out.toByteArray(), Type.getType(CI).getClassName(), empty(Type.getType(CI).getInternalName()));
        ClassLoader loader = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String n) throws ClassNotFoundException {
                byte[] b = classes.get(n);
                if (b == null) throw new ClassNotFoundException(n);
                return defineClass(n, b, 0, b.length);
            }
        };
        var run = java.util.Arrays.stream(loader.loadClass("gen.Dummies").getDeclaredMethods()).filter(m -> m.getName().equals("h$uc")).findFirst().orElseThrow();
        run.invoke(null, new Object[] {null});
    }

    private static byte[] empty(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        return w.toByteArray();
    }

    @Test
    void queuedRenderingIsNotTheSameMoment() {
        assertTrue(MixinRetarget.deferred("(Lnet/minecraft/class_4597;)V", "(Lnet/minecraft/class_11659;)V"));
        assertFalse(MixinRetarget.deferred("(Lnet/minecraft/class_4597;I)V", "(Lnet/minecraft/class_4597;)V"));
    }

    // ---- two invented game versions ----

    /** net.game.Thing (a, class_1): tick (b, method_1), helper (c, method_2), size (e, method_3) and the field count (d, field_1). */
    private Game game(String version, String tick, String size) throws IOException {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "a", null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PRIVATE, "d", "I", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "b", tick, null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "a", "c", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "c", "()V", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "e", size, null, null);
        m.visitCode();
        m.visitInsn(size.endsWith("V") ? Opcodes.NOP : Opcodes.ICONST_0);
        m.visitInsn(size.endsWith("V") ? Opcodes.RETURN : Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        w.visitEnd();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(cache.resolve(version + "-client.jar")))) {
            zip.putNextEntry(new ZipEntry("a.class"));
            zip.write(w.toByteArray());
        }
        Files.writeString(cache.resolve(version + ".json"), "{\"downloads\":{\"client\":{},\"client_mappings\":{}}}");
        Files.writeString(cache.resolve(version + "-intermediary.tiny"), String.join("\n", "tiny\t2\t0\tofficial\tintermediary",
                "c\ta\tnet/minecraft/class_1", "\tm\t" + tick + "\tb\tmethod_1", "\tm\t()V\tc\tmethod_2",
                "\tm\t" + size + "\te\tmethod_3", "\tf\tI\td\tfield_1"));
        String args = tick.equals("(I)V") ? "int" : "int,boolean", type = size.endsWith("V") ? "void" : "int";
        Files.writeString(cache.resolve(version + "-client_mappings.txt"), String.join("\n", "net.game.Thing -> a:", "    int count -> d",
                "    void tick(" + args + ") -> b", "    void helper() -> c", "    " + type + " size() -> e"));
        return new Game(version, cache);
    }

    private static void at(AnnotationVisitor a, boolean array, String value, String target) {
        AnnotationVisitor list = array ? a.visitArray("at") : a;
        AnnotationVisitor at = list.visitAnnotation(array ? null : "at", SPONGE + "injection/At;");
        at.visit("value", value);
        if (target != null) at.visit("target", target);
        at.visitEnd();
        if (array) list.visitEnd();
    }

    /** A mixin into {@code target} with an inject on {@code method}, a shadow method called from it, and an accessor. */
    private static byte[] mixin(String target, String method, String handler, String helper, String at, boolean accessor) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "mod/M", null, "java/lang/Object", null);
        AnnotationVisitor a = w.visitAnnotation(SPONGE + "Mixin;", false);
        AnnotationVisitor list = a.visitArray("value");
        list.visit(null, Type.getObjectType(target));
        list.visitEnd();
        a.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_ABSTRACT, helper, "()V", null, null);
        m.visitAnnotation(SPONGE + "Shadow;", true).visitEnd();
        m.visitEnd();
        if (accessor) {
            m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getCount", "()I", null, null);
            m.visitAnnotation(SPONGE + "gen/Accessor;", true).visitEnd();
            m.visitEnd();
        }
        m = w.visitMethod(Opcodes.ACC_PRIVATE, "hook", handler, null, null);
        a = m.visitAnnotation(SPONGE + "injection/Inject;", true);
        list = a.visitArray("method");
        list.visit(null, method);
        list.visitEnd();
        at(a, true, at == null ? "HEAD" : "INVOKE", at);
        a.visitEnd();
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "mod/M", helper, "()V", false);
        if (handler.startsWith("(I")) {
            m.visitVarInsn(Opcodes.ILOAD, 1);
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    private static MethodNode method(ClassNode c, String name) {
        return c.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    private static Object value(MethodNode m, String key) {
        return Verifier.value(Verifier.annotations(m).get(0), key);
    }

    @Test
    void neoForgeMixinsGetIntermediaryNames() throws IOException {
        Game game = game("1", "(I)V", "()I");
        byte[] in = mixin("net/game/Thing", "tick", "(I" + CI + ")V", "helper", "Lnet/game/Thing;helper()V", true);
        Report report = new Report();
        MixinNames names = new MixinNames(game, List.of(in), game.mojang().classes()::get, report);
        ClassNode raw = node(names.prepare(in)), out = new ClassNode();
        raw.accept(new org.objectweb.asm.commons.ClassRemapper(out, names.remapper()));

        assertEquals(Set.of(), report.blockers);
        assertEquals(List.of("net/minecraft/class_1"), Mixins.targets(out));
        MethodNode hook = method(out, "hook");
        assertEquals(List.of("method_1(I)V"), value(hook, "method"));
        AnnotationNode at = Mixins.points(Verifier.annotations(hook).get(0)).get(0);
        assertEquals("Lnet/minecraft/class_1;method_2()V", Verifier.value(at, "target"));
        assertEquals("field_1", value(method(out, "getCount"), "value"), "the name inferred from getCount");
        assertNotNull(method(out, "method_2"), "shadow declarations follow the target");
        for (var i : hook.instructions) if (i instanceof MethodInsnNode c) assertEquals("method_2", c.name);
    }

    private Report retarget(Map<String, byte[]> files, String newTick, String newSize) throws IOException {
        Game old = game("1", "(I)V", "()I"), now = game("2", newTick, newSize);
        Report report = new Report();
        Remapper none = new Remapper() { };
        new MixinRetarget(new MixinGames(old, now, none), Rules.load(), new Universe(List.of(now.classes)), false, report).apply(files, Set.of("mod/M"));
        return report;
    }

    @Test
    void newParametersAreFollowedAndReported() throws IOException {
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class",
                mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_2", null, false)));
        Report report = retarget(files, "(IZ)V", "()I");
        MethodNode hook = method(node(files.get("mod/M.class")), "hook$uc");
        assertEquals("(IZ" + CI + ")V", hook.desc);
        assertEquals(List.of("method_1(IZ)V"), value(hook, "method"));
        assertEquals(1, report.warnings.size());
        assertTrue(report.warnings.toString().contains("method_1(I)V -> method_1(IZ)V"), report.warnings.toString());
    }

    /** Mixin refuses a class whose shadow is not there, so one that nothing calls goes; one in use stays to be reported. */
    @Test
    void anUnusedShadowThatIsGoneIsRemoved() throws IOException {
        ClassNode mixin = node(mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_8", null, false));
        MethodNode unused = new MethodNode(Opcodes.ACC_ABSTRACT, "method_9", "()V", null, null);
        unused.visibleAnnotations = new java.util.ArrayList<>(List.of(new AnnotationNode(SPONGE + "Shadow;")));
        mixin.methods.add(unused);
        ClassWriter w = new ClassWriter(0);
        mixin.accept(w);
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class", w.toByteArray()));
        Report report = retarget(files, "(I)V", "()I");
        List<String> left = node(files.get("mod/M.class")).methods.stream().map(m -> m.name).toList();
        assertFalse(left.contains("method_9"), left.toString());
        assertTrue(left.contains("method_8"), left.toString());
        assertTrue(report.warnings.toString().contains("removed unused shadow method mod/M.method_9"), report.warnings.toString());
    }

    /** A mixin that extends another reaches its shadow through its own name, so that one is in use too. */
    @Test
    void aShadowCalledThroughASubclassStays() throws IOException {
        byte[] parent = mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_8", null, false);
        ClassNode declares = node(parent);
        MethodNode shadow = new MethodNode(Opcodes.ACC_ABSTRACT, "method_9", "()V", null, null);
        shadow.visibleAnnotations = new java.util.ArrayList<>(List.of(new AnnotationNode(SPONGE + "Shadow;")));
        declares.methods.add(shadow);
        ClassWriter w = new ClassWriter(0);
        declares.accept(w);
        ClassWriter child = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        child.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "mod/Child", null, "mod/M", null);
        MethodVisitor m = child.visitMethod(Opcodes.ACC_PUBLIC, "use", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "mod/Child", "method_9", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        child.visitEnd();
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class", w.toByteArray(), "mod/Child.class", child.toByteArray()));
        Report report = retarget(files, "(I)V", "()I");
        List<String> left = node(files.get("mod/M.class")).methods.stream().map(x -> x.name).toList();
        assertTrue(left.contains("method_9"), left.toString());
        assertFalse(report.warnings.toString().contains("unused shadow"), report.warnings.toString());
    }

    /** The captured locals of a handler written for (long, String) on a method that now declares (int, String, long). */
    @Test
    void reorderedLocalsReachTheHandler() throws Exception {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "gen/Locals", null, "java/lang/Object", null);
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "h", "(" + CI + "JLjava/lang/String;)Ljava/lang/String;", null, null);
        h.visitVarInsn(Opcodes.ALOAD, 3);
        h.visitVarInsn(Opcodes.LLOAD, 1);
        h.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf", "(J)Ljava/lang/String;", false);
        h.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat", "(Ljava/lang/String;)Ljava/lang/String;", false);
        h.visitInsn(Opcodes.ARETURN);
        h.visitMaxs(3, 4);
        AnnotationNode inject = new AnnotationNode(SPONGE + "injection/Inject;");
        h.visibleAnnotations = new java.util.ArrayList<>(List.of(inject));
        c.methods.add(h);

        MethodNode w = MixinHandlers.relocal(c, h, 1, Type.getArgumentTypes("(ILjava/lang/String;J)V"), new int[] {2, 1});
        assertEquals("(" + CI + "ILjava/lang/String;J)Ljava/lang/String;", w.desc);
        assertEquals(List.of(inject), w.visibleAnnotations);
        ClassWriter out = new ClassWriter(0);
        c.accept(out);
        Map<String, byte[]> classes = Map.of("gen.Locals", out.toByteArray(), Type.getType(CI).getClassName(), empty(Type.getType(CI).getInternalName()));
        ClassLoader loader = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String n) throws ClassNotFoundException {
                byte[] b = classes.get(n);
                if (b == null) throw new ClassNotFoundException(n);
                return defineClass(n, b, 0, b.length);
            }
        };
        var run = java.util.Arrays.stream(loader.loadClass("gen.Locals").getDeclaredMethods()).filter(m -> m.getName().equals("h$locals")).findFirst().orElseThrow();
        assertEquals("x7", run.invoke(null, null, 1, "x", 7L));
    }

    @Test
    void aChangedReturnTypeIsNotFollowed() throws IOException {
        byte[] in = mixin("net/minecraft/class_1", "method_3()I", "(" + CIR + ")V", "method_2", null, false);
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class", in));
        Report report = retarget(files, "(I)V", "()V");
        assertEquals(in, files.get("mod/M.class"));
        assertTrue(report.warnings.isEmpty());
    }

    @Test
    void membersAddedByMixinsAreKnown() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "mod/M", null, "java/lang/Object", null);
        AnnotationVisitor a = w.visitAnnotation(SPONGE + "Mixin;", false);
        AnnotationVisitor list = a.visitArray("value");
        list.visit(null, Type.getObjectType("net/minecraft/class_1"));
        list.visitEnd();
        a.visitEnd();
        w.visitMethod(Opcodes.ACC_PUBLIC, "id", "()I", null, null).visitEnd();
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "unimplemented", "()V", null, null).visitEnd();
        w.visitMethod(Opcodes.ACC_PRIVATE, "hidden", "()V", null, null).visitEnd();
        java.util.Set<String> added = new java.util.HashSet<>();
        ClassNode n = new ClassNode();
        new ClassReader(w.toByteArray()).accept(n, ClassReader.SKIP_CODE);
        Mixins.added(n, new Universe(List.of()), added);
        assertEquals(Set.of("net/minecraft/class_1.id()I"), added);
    }

    @Test
    void namesAreToldFromTheCode() {
        assertTrue(JarNames.mojang(List.of(mixin("net/minecraft/x", "a", "()V", "b", "Lx;b()V", false), uses("net/minecraft/world/item/Item"))));
        assertFalse(JarNames.mojang(List.of(uses("net/minecraft/class_1"), uses("net/minecraft/class_2$class_3"), uses("net/minecraft/server/MinecraftServer"))));
        assertFalse(JarNames.mojang(List.of(uses("some/other/Mod"))));
    }

    /** What a forced conversion does about each kind of broken mixin, found by the real check. */
    private Map<String, byte[]> forced(byte[] mixin, Report report) throws IOException {
        Game old = game("1", "(I)V", "()I"), now = game("2", "(IZ)V", "()V");
        new MixinVerifier(now, null, new MixinGames(old, now, new Remapper() { }), false, report).verify(node(mixin));
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class", mixin,
                "fabric.mod.json", "{\"mixins\":[\"m.json\"]}".getBytes(StandardCharsets.UTF_8),
                "m.json", "{\"package\":\"mod\",\"mixins\":[\"M\"],\"client\":[\"Other\"]}".getBytes(StandardCharsets.UTF_8)));
        ForcedMixins.apply(files, report);
        return files;
    }

    @Test
    void forcedConversionsLeaveBrokenMixinsOut() throws IOException {
        Report lostHook = new Report();
        Map<String, byte[]> files = forced(mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_2", null, false), lostHook);
        assertFalse(lostHook.ok());
        assertEquals(0, value(method(node(files.get("mod/M.class")), "hook"), "require"));
        assertTrue(new String(files.get("m.json"), StandardCharsets.UTF_8).contains("\"M\""));

        Report changed = new Report();
        files = forced(mixin("net/minecraft/class_1", "method_1", "(I" + CIR + ")V", "method_2", null, false), changed);
        assertFalse(changed.ok());
        assertTrue(node(files.get("mod/M.class")).methods.stream().noneMatch(m -> m.name.equals("hook")), changed.toString());

        Report lostShadow = new Report();
        files = forced(mixin("net/minecraft/class_1", "method_2", "(" + CI + ")V", "method_9", null, false), lostShadow);
        assertTrue(lostShadow.ok(), "a shadow that never existed is not held against the mod");
        lostShadow = new Report();
        lostShadow.broken("mod/M", "", ForcedMixins.Fix.MIXIN);
        files = forced(mixin("net/minecraft/class_1", "method_2", "(" + CI + ")V", "method_2", null, false), lostShadow);
        String config = new String(files.get("m.json"), StandardCharsets.UTF_8);
        assertFalse(config.contains("\"M\""), config);
        assertTrue(config.contains("Other") && lostShadow.warnings.toString().contains("left out"));
    }

    @Test
    void forcedNestedModDropsOnlyWrappersWithIncompatibleConstructorOperands() throws IOException {
        Game game = game("2", "(I)V", "()I");
        MethodNode tick = method(game.node("net/minecraft/class_1"), "method_1");
        tick.instructions.clear();
        tick.visitTypeInsn(Opcodes.NEW, "java/lang/StringBuilder");
        tick.visitInsn(Opcodes.DUP);
        tick.visitLdcInsn("start");
        tick.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/StringBuilder", "<init>", "(Ljava/lang/String;)V", false);
        tick.visitInsn(Opcodes.POP);
        tick.visitInsn(Opcodes.RETURN);
        tick.visitMaxs(3, 2);

        ClassNode mixin = node(mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_2", null, false));
        String operation = Mixins.EXTRAS + "injector/wrapoperation/Operation;";
        for (var entry : Map.of("tooMany", "Ljava/lang/String;J", "wrongType", "I",
                "current", "Ljava/lang/String;", "coerced", "Ljava/lang/Object;").entrySet()) {
            String desc = "(" + entry.getValue() + operation + "I)Ljava/lang/StringBuilder;";
            MethodVisitor wrapper = mixin.visitMethod(Opcodes.ACC_PRIVATE, entry.getKey(), desc, null, null);
            if (entry.getKey().equals("coerced")) {
                wrapper.visitParameterAnnotation(0, SPONGE + "injection/Coerce;", true).visitEnd();
            }
            AnnotationVisitor wrap = wrapper.visitAnnotation(Mixins.EXTRAS + "injector/wrapoperation/WrapOperation;", true);
            AnnotationVisitor selected = wrap.visitArray("method");
            selected.visit(null, "method_1(I)V");
            selected.visitEnd();
            at(wrap, true, "NEW", "Ljava/lang/StringBuilder;");
            wrap.visit("require", 0);
            wrap.visitEnd();
            wrapper.visitCode();
            wrapper.visitInsn(Opcodes.ACONST_NULL);
            wrapper.visitInsn(Opcodes.ARETURN);
            wrapper.visitMaxs(0, 0);
            wrapper.visitEnd();
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        mixin.accept(writer);
        Report report = new Report();
        new MixinVerifier(game, null, null, true, report).verify(node(writer.toByteArray()));
        assertEquals(2, report.blockers.size(), report.blockers::toString);
        assertTrue(report.blockers.stream().allMatch(s -> s.contains("constructor with different arguments")));

        String nested = "META-INF/jarjar/library.jar";
        Map<String, byte[]> files = new HashMap<>(Map.of(nested, Converter.zip(Map.of("mod/M.class", writer.toByteArray()))));
        ForcedMixins.apply(files, report);
        ClassNode kept = node(Game.unzip(files.get(nested)).get("mod/M.class"));
        assertEquals(Set.of("method_2", "hook", "current", "coerced"), kept.methods.stream()
                .map(m -> m.name).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void optionalHooksLowerTheMinimumOfAnEmptyGroup() throws IOException {
        ClassNode c = node(mixin("net/minecraft/class_1", "method_1(I)V", "(I" + CI + ")V", "method_2", null, false));
        MethodNode hook = method(c, "hook");
        AnnotationNode group = new AnnotationNode(SPONGE + "injection/Group;");
        group.values = new java.util.ArrayList<>(List.of("name", "optional_group", "min", 1, "max", 1));
        if (hook.invisibleAnnotations == null) hook.invisibleAnnotations = new java.util.ArrayList<>();
        hook.invisibleAnnotations.add(group);
        ClassWriter writer = new ClassWriter(0);
        c.accept(writer);
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/M.class", writer.toByteArray()));

        ForcedMixins.optional(files, new Report());

        ClassNode converted = node(files.get("mod/M.class"));
        MethodNode convertedHook = method(converted, "hook");
        assertEquals(0, Verifier.value(Verifier.annotations(convertedHook).stream().filter(Mixins::injector).findFirst().orElseThrow(), "require"));
        assertTrue(Verifier.annotations(convertedHook).stream().noneMatch(a -> a.desc.equals(SPONGE + "injection/Group;")));
    }

    private static byte[] uses(String superName) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/Uses", null, superName, null);
        return w.toByteArray();
    }

    @Test
    void refmapsAreWrittenIntoTheAnnotations() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("mod/M.class", mixin("net/minecraft/class_1", "tick", "(I" + CI + ")V", "method_2", "Lnet/game/Thing;helper()V", false));
        files.put("m.json", "{\"package\":\"mod\",\"refmap\":\"r.json\",\"mixins\":[\"M\"]}".getBytes(StandardCharsets.UTF_8));
        files.put("r.json", ("{\"mappings\":{\"mod/M\":{\"tick\":\"Lnet/minecraft/class_1;method_1(I)V\","
                + "\"Lnet/game/Thing;helper()V\":\"Lnet/minecraft/class_1;method_2()V\"}}}").getBytes(StandardCharsets.UTF_8));
        Mixins.inlineRefmaps(files, List.of("m.json"));
        MethodNode hook = method(node(files.get("mod/M.class")), "hook");
        assertEquals(List.of("Lnet/minecraft/class_1;method_1(I)V"), value(hook, "method"));
        assertEquals("Lnet/minecraft/class_1;method_2()V", Verifier.value(Mixins.points(Verifier.annotations(hook).get(0)).get(0), "target"));
        assertFalse(Mixins.json(files.get("m.json")).has("refmap"));
    }
}
