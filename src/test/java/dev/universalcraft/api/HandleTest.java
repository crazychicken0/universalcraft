package dev.universalcraft.api;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** The handles are game classes with our interfaces added, and the API jar stands on its own. */
class HandleTest {
    /** Each handle interface and the game classes (in Mojang's names, the same on both versions) that carry it. */
    private static final Map<Class<?>, List<String>> HANDLES = Map.of(
            UPos.class, List.of("net/minecraft/core/BlockPos"),
            ULevel.class, List.of("net/minecraft/world/level/Level", "net/minecraft/server/level/WorldGenRegion"),
            UBlockState.class, List.of("net/minecraft/world/level/block/state/BlockState"),
            UPlayer.class, List.of("net/minecraft/world/entity/player/Player"),
            UEntity.class, List.of("net/minecraft/world/entity/Entity"));

    /** What this mod's mixins add to game classes: interfaces and methods, by target class. */
    private record Added(Map<String, Set<String>> interfaces, Map<String, Set<String>> methods) { }

    @Test
    void noGameMethodHidesAHandleMethodOn1_21_10() throws Exception {
        check(Path.of(BlockPos.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
    }

    @Test
    void noGameMethodHidesAHandleMethodOn26_4() throws Exception {
        String games = System.getProperty("universalcraft.games");
        assumeTrue(games != null && Files.exists(Path.of(games, "26.4-client.jar")), "no 26.4 game files (-Pgames=)");
        check(Path.of(games, "26.4-client.jar"));
    }

    private static void check(Path gameJar) throws Exception {
        Added added = added();
        Set<String> wanted = new HashSet<>();
        Map<String, ClassNode> game = new HashMap<>();
        try (JarFile jar = new JarFile(gameJar.toFile())) {
            for (var e : Collections.list(jar.entries())) {
                if (!e.getName().endsWith(".class") || !(e.getName().startsWith("net/minecraft/") || e.getName().startsWith("com/mojang/"))) continue;
                ClassNode n = new ClassNode();
                try (InputStream in = jar.getInputStream(e)) {
                    new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_CODE);
                }
                game.put(n.name, n);
            }
        }
        List<String> hidden = new ArrayList<>();
        int defaults = 0;
        for (var handle : HANDLES.entrySet()) {
            for (Method method : handle.getKey().getDeclaredMethods()) {
                if (!method.isDefault()) continue;
                defaults++;
                // Name and parameter types: what Java overrides by.
                String desc = Type.getMethodDescriptor(method);
                String key = method.getName() + desc.substring(0, desc.indexOf(')') + 1);
                for (String target : handle.getValue()) {
                    assertTrue(game.containsKey(target), target + " is not in " + gameJar);
                    Set<String> related = new TreeSet<>();
                    ancestors(game, added, target, related);
                    for (String c : game.keySet()) {
                        Set<String> up = new HashSet<>();
                        ancestors(game, added, c, up);
                        if (up.contains(target)) related.addAll(up);
                    }
                    for (String c : related) {
                        ClassNode n = game.get(c);
                        if (n != null) {
                            n.methods.stream().filter(m -> (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0)
                                    .filter(m -> (m.name + m.desc.substring(0, m.desc.indexOf(')') + 1)).equals(key))
                                    .forEach(m -> hidden.add(c + "." + m.name + m.desc + " hides " + handle.getKey().getSimpleName()));
                        }
                        for (String iface : added.interfaces.getOrDefault(c, Set.of())) {
                            if (iface.equals(Type.getInternalName(handle.getKey()))) continue;
                            for (Method other : Class.forName(iface.replace('/', '.'), false, HandleTest.class.getClassLoader()).getMethods()) {
                                String d = Type.getMethodDescriptor(other);
                                if ((other.getName() + d.substring(0, d.indexOf(')') + 1)).equals(key) && !other.getDeclaringClass().isAssignableFrom(handle.getKey())) {
                                    hidden.add(iface + " (on " + c + ") also has " + key);
                                }
                            }
                        }
                        if (added.methods.getOrDefault(c, Set.of()).contains(key)) hidden.add("a mixin adds " + key + " to " + c);
                    }
                }
            }
        }
        assertTrue(defaults >= 12, "only " + defaults + " handle methods found");
        assertEquals(List.of(), hidden.stream().distinct().toList());
    }

    private static void ancestors(Map<String, ClassNode> game, Added added, String name, Set<String> into) {
        if (name == null || !into.add(name)) return;
        ClassNode n = game.get(name);
        if (n == null) return;
        ancestors(game, added, n.superName, into);
        n.interfaces.forEach(i -> ancestors(game, added, i, into));
    }

    private static Added added() throws Exception {
        Path classes = Path.of(dev.universalcraft.backend.NativeStart.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Added added = new Added(new HashMap<>(), new HashMap<>());
        try (Stream<Path> files = Files.walk(classes)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class") && p.toString().contains("mixin")).toList()) {
                ClassNode n = new ClassNode();
                new ClassReader(Files.readAllBytes(file)).accept(n, ClassReader.SKIP_CODE);
                for (String target : targets(Files.readAllBytes(file))) {
                    added.interfaces.computeIfAbsent(target, k -> new HashSet<>()).addAll(n.interfaces);
                    n.methods.stream().filter(m -> (m.access & Opcodes.ACC_PUBLIC) != 0 && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0
                                    && !m.name.startsWith("<"))
                            .forEach(m -> added.methods.computeIfAbsent(target, k -> new HashSet<>())
                                    .add(m.name + m.desc.substring(0, m.desc.indexOf(')') + 1)));
                }
            }
        }
        assertTrue(added.interfaces.get("net/minecraft/core/BlockPos").contains(Type.getInternalName(UPos.class)), "the mixins were not read");
        return added;
    }

    private static List<String> targets(byte[] mixin) {
        List<String> out = new ArrayList<>();
        new ClassReader(mixin).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if (!desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String n, Object value) {
                                out.add(value instanceof Type t ? t.getInternalName() : value.toString().replace('.', '/'));
                            }
                        };
                    }
                };
            }
        }, ClassReader.SKIP_CODE);
        return out;
    }

    @Test
    void theApiJarRefersOnlyToItselfAndTheJdk() throws Exception {
        String built = System.getProperty("universalcraft.apiJar");
        assertTrue(built != null && Files.exists(Path.of(built)), "the apiJar task did not run: " + built);
        Set<String> outside = new TreeSet<>();
        List<String> names = new ArrayList<>();
        try (JarFile jar = new JarFile(built)) {
            for (ZipEntry e : Collections.list(jar.entries())) {
                if (e.isDirectory() || e.getName().startsWith("META-INF/")) continue;
                assertTrue(e.getName().startsWith("dev/universalcraft/api/") && e.getName().endsWith(".class"), e.getName());
                names.add(e.getName().replace(".class", "").replace('/', '.'));
                Remapper collect = new SimpleRemapper(Map.of()) {
                    @Override
                    public String map(String name) {
                        if (!name.startsWith("java/") && !name.startsWith("dev/universalcraft/api/")) outside.add(name);
                        return name;
                    }
                };
                try (InputStream in = jar.getInputStream(e)) {
                    new ClassReader(in.readAllBytes()).accept(new ClassRemapper(new ClassNode(), collect), 0);
                }
            }
        }
        assertEquals(Set.of(), outside);
        assertTrue(names.contains("dev.universalcraft.api.UMod"), names.toString());
        // It loads without the game, or anything else, around it.
        try (URLClassLoader alone = new URLClassLoader(new URL[]{Path.of(built).toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            for (String name : names) {
                Class<?> c = Class.forName(name, true, alone);
                c.getDeclaredMethods();
                c.getDeclaredConstructors();
            }
        }
    }
}
