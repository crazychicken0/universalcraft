package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * NeoForge's own API classes, taken from a NeoForge jar the user has, to fill the gaps of the bundled API layer for mods
 * made for that NeoForge's game version. The layer's classes always win: a class is taken only when the layer has no class
 * of its name (of its outer class, for a nested one). Nothing of NeoForge's loading is taken: no mixins, access
 * transformers, coremods, services or event subscribers. Taking a class does not wire it up, so every event and registry
 * that comes this way is reported.
 */
final class NeoCarry {
    private static final String EVENT = "net/neoforged/bus/api/Event";
    private static final String DATA_MAPS = "net/neoforged/neoforge/registries/datamaps/";

    private final Map<String, byte[]> files;
    /** The NeoForge version, and the game version it was made for. */
    final String version, game;
    private final Predicate<String> ours;

    NeoCarry(byte[] jar) throws IOException {
        this(Game.unzip(jar), name -> NeoCarry.class.getClassLoader().getResource(name + ".class") != null);
    }

    NeoCarry(Map<String, byte[]> files, Predicate<String> ours) throws IOException {
        this.files = files;
        this.ours = ours;
        byte[] toml = files.get("META-INF/neoforge.mods.toml");
        if (toml == null) throw new IOException("not a NeoForge jar: it has no META-INF/neoforge.mods.toml");
        this.version = ForgePath.version(files, Toml.parse(new String(toml, StandardCharsets.UTF_8)).tables("mods").get(0));
        this.game = gameOf(version);
    }

    /** NeoForge 21.1.x is for Minecraft 1.21.1, 21.0.x for 1.21; from 26.1 on the first two numbers are the game's. */
    static String gameOf(String version) {
        String[] n = version.split("[.\\-+]");
        if (n.length < 2) return version;
        if (n[0].equals("20") || n[0].equals("21")) return "1." + n[0] + (n[1].equals("0") ? "" : "." + n[1]);
        return n[0] + "." + n[1];
    }

    /** Only a mod made for the very same game version may see these classes: their API differs between versions. */
    boolean appliesTo(String source) {
        return game.equals(source);
    }

    private boolean available(String name) {
        if (!name.startsWith("net/neoforged/") || name.startsWith("net/neoforged/neoforge/mixins/")) return false;
        // Class by class: a nested class our own class lacks can come from NeoForge (an event among the events we have).
        return files.containsKey(name + ".class") && !ours.test(name);
    }

    private static Set<String> names(byte[] bytes) {
        Set<String> out = new TreeSet<>();
        new ClassReader(bytes).accept(new ClassRemapper(new ClassWriter(0), new Remapper() {
            @Override
            public String map(String name) {
                out.add(name);
                return name;
            }
        }), ClassReader.SKIP_DEBUG);
        return out;
    }

    /** The classes to take that {@code mods}' classes name, directly or through each other. */
    Set<String> needed(Collection<byte[]> mods) {
        Set<String> out = new TreeSet<>();
        Deque<String> work = new ArrayDeque<>();
        for (byte[] c : mods) {
            for (String n : names(c)) if (available(n) && out.add(n)) work.add(n);
        }
        while (!work.isEmpty()) {
            for (String n : names(files.get(work.pop() + ".class"))) if (available(n) && out.add(n)) work.add(n);
        }
        return out;
    }

    /**
     * The files of the carried library: every class that may be taken, so that it is the same whichever mods asked, and
     * NeoForge's tags, damage types and data maps. Only {@link #needed} classes are checked.
     */
    Map<String, byte[]> library() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (var e : files.entrySet()) {
            String name = e.getKey();
            if (name.endsWith(".class") ? available(name.substring(0, name.length() - 6))
                    : name.startsWith("data/") && name.contains("/tags/") || name.startsWith("data/neoforge/damage_type/")
                    || name.startsWith("data/neoforge/data_maps/") || name.startsWith("assets/")) out.put(name, e.getValue());
        }
        return out;
    }

    /**
     * 26.4 block entities already implement ForgeBlockEntity. Once model types are shared, the carried
     * extension and a mod's subinterface must refine that same default, or JVM lookup sees two unrelated
     * implementations of getModelData. Leave mod methods and the carried getModelData body intact.
     */
    static void linkBlockEntityModelData(Map<String, byte[]> library) {
        String path = "net/neoforged/neoforge/common/extensions/IBlockEntityExtension.class";
        String base = "dev/universalcraft/render/ext/ForgeBlockEntity";
        byte[] bytes = library.get(path);
        if (bytes == null) return;
        ClassNode extension = new ClassNode();
        new ClassReader(bytes).accept(extension, 0);
        if ((extension.access & Opcodes.ACC_INTERFACE) == 0 || extension.interfaces.contains(base)
                || extension.methods.stream().noneMatch(m -> m.name.equals("getModelData")
                && m.desc.equals("()Lnet/minecraftforge/client/model/data/ModelData;"))) return;
        extension.interfaces.add(base);
        if (extension.signature != null) extension.signature += "L" + base + ";";
        // The 21.1 refresh hook asks Level for the old client cache. Fabric collects fresh data on each
        // rebuild, so inherit ForgeBlockEntity's refresh hook in place of this unavailable cache lookup.
        extension.methods.removeIf(method -> {
            if (!method.name.equals("requestModelDataUpdate") || !method.desc.equals("()V")) return false;
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals("net/minecraft/world/level/Level")
                        && call.name.equals("getModelDataManager")
                        && call.desc.equals("()Lnet/neoforged/neoforge/client/model/data/ModelDataManager;")) return true;
            }
            return false;
        });
        ClassWriter writer = new ClassWriter(0);
        extension.accept(writer);
        library.put(path, writer.toByteArray());
    }

    /** Why each of these classes does nothing yet, for those that only work once something of ours uses them. */
    Map<String, String> unwired(Set<String> classes) {
        Map<String, String> out = new TreeMap<>();
        for (String name : classes) {
            if (name.contains("/client/model/generators/") || name.contains("/common/data/") || name.startsWith("net/neoforged/neoforge/data/")) continue;
            // NeoDataMaps posts the carried event and reads ordinary data maps for server-side holder lookups.
            if (name.equals(DATA_MAPS + "RegisterDataMapTypesEvent") || name.equals(DATA_MAPS + "DataMapType$Builder")) continue;
            String why = name.equals(DATA_MAPS + "DataMapType")
                    ? "server holder lookups only (client sync, conditions and custom mergers are unsupported)"
                    : name.startsWith(DATA_MAPS + "builtin/") ? "read by holder lookups without automatic integration into vanilla mechanics"
                    : event(name) ? "nothing fires this event"
                    : name.contains("/capabilities/") ? "capabilities are not looked up"
                    : name.contains("/registries/") ? "this registry is not created or read"
                    : name.contains("/attachment/") ? "attachments are not stored"
                    : name.contains("/network/") ? "not connected to the game's networking"
                    : name.matches(".*Extensions?(\\$.*)?$") ? "the game does not call these hooks"
                    : null;
            if (why != null) out.put(name, why);
        }
        return out;
    }

    private boolean event(String name) {
        while (name != null) {
            if (name.equals(EVENT)) return true;
            byte[] c = files.get(name + ".class");
            name = c == null ? null : new ClassReader(c).getSuperName();
        }
        return false;
    }
}
