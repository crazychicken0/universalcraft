package dev.universalcraft.loader;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * -Duc.dryRun=true: checks the launch up to, not including, the game's main method. Classes are loaded and linked
 * (bytecode verified) but never initialized, so no game code runs and no window opens.
 *
 * -Duc.dryRun=deep goes on: it links every class of the converted mods, starts the game's registries
 * (SharedConstants, Bootstrap) and runs the main and client (or server) entrypoints, headless. There is no Minecraft
 * instance and no window, so what needs one fails here only; such failures are marked. Model loading, renderers, key
 * mappings and other events the running client posts later are not reached.
 */
final class DryRun {
    private static final String INSTANCE = " [only because there is no Minecraft instance here]";

    private static final String DATAGEN = " [data generator class, which the game never loads]";

    static void run(FabricLoaderImpl loader, UcClassLoader cl, String entrypoint, EnvType env, Path gameDir) {
        List<String> bad = new ArrayList<>();
        if (link(cl, entrypoint, bad)) Main.log("dry run: resolved " + entrypoint + " through " + cl.getName() + ", main not called");
        if (env == EnvType.CLIENT) link(cl, "net.minecraft.client.Minecraft", bad);

        // Load every class a mixin still waits for: a mixin that does not apply fails here instead of in the game.
        try {
            MixinEnvironment.getCurrentEnvironment().audit();
            Main.log("dry run: mixin audit done, every mixin target loaded");
        } catch (Throwable e) {
            bad.add("mixin audit: " + e);
            e.printStackTrace(System.out);
        }

        String[] keys = env == EnvType.CLIENT ? new String[] { "main", "client" } : new String[] { "main", "server" };
        int checked = 0;
        for (String key : keys) {
            for (EntrypointContainer<Object> c : loader.getEntrypointContainers(key, Object.class)) {
                String def = c.getDefinition(); // the string only: nothing is instantiated
                int sep = def.indexOf("::");
                if (link(cl, sep < 0 ? def : def.substring(0, sep), bad)) checked++;
            }
        }
        Main.log("dry run: " + checked + " entrypoint classes load and verify");

        if (Main.deepDryRun()) deep(loader, cl, keys, gameDir, bad);

        long instance = bad.stream().filter(b -> b.contains(INSTANCE)).count();
        long datagen = bad.stream().filter(b -> b.contains(DATAGEN)).count();
        for (String b : bad) Main.error("dry run: " + b);
        Main.log("dry run SUMMARY: environment=" + env + " mods=" + loader.getAllMods().size() + " problems=" + (bad.size() - instance - datagen)
                + (Main.deepDryRun() ? " instanceOnly=" + instance + " dataGenerators=" + datagen : ""));
        System.out.flush();
        System.exit(bad.size() == instance + datagen ? 0 : 1);
    }

    private static void deep(FabricLoaderImpl loader, UcClassLoader cl, String[] keys, Path gameDir, List<String> bad) {
        Main.log("dry run deep: linking every class of the converted mods");
        linkAll(loader, cl, bad);
        try {
            Class.forName("net.minecraft.SharedConstants", true, cl).getMethod("tryDetectVersion").invoke(null);
            Class.forName("net.minecraft.server.Bootstrap", true, cl).getMethod("bootStrap").invoke(null);
            Main.log("dry run deep: game registries started");
        } catch (Throwable e) {
            bad.add("starting the game's registries: " + chain(e));
            return;
        }
        try {
            loader.prepareModInit(gameDir, null);
        } catch (Throwable e) {
            Main.log("dry run deep: prepareModInit: " + e);
        }
        for (String key : keys) {
            for (EntrypointContainer<?> c : loader.getEntrypointContainers(key, type(key))) {
                String what = key + " entrypoint of " + c.getProvider().getMetadata().getId() + " (" + c.getDefinition() + ")";
                try {
                    Object o = c.getEntrypoint();
                    if (key.equals("main") && o instanceof ModInitializer m) m.onInitialize();
                    else if (key.equals("client") && o instanceof ClientModInitializer m) m.onInitializeClient();
                    else if (key.equals("server") && o instanceof DedicatedServerModInitializer m) m.onInitializeServer();
                } catch (Throwable e) {
                    bad.add(what + ": " + chain(e));
                }
            }
        }
        if (keys[1].equals("client")) later(loader, cl, bad);
        // Failures the converted mods' own start-up recorded and went on from.
        Object recorded = System.getProperties().get("uc.startFailures");
        if (recorded instanceof List<?> list) {
            for (Object o : list) {
                String s = o.toString();
                bad.add(s + (needsInstance(s) ? INSTANCE : ""));
            }
        }
        Main.log("dry run deep: entrypoints run");
    }

    /** What the client does later and needs no window: its events, and the static initialisers of the mods' client classes. */
    private static void later(FabricLoaderImpl loader, UcClassLoader cl, List<String> bad) {
        try {
            Class.forName("dev.universalcraft.models.C27DryRun", true, cl).getMethod("run", List.class).invoke(null, bad);
        } catch (Throwable e) {
            bad.add("later client events: " + chain(e));
        }
        int inits = 0;
        for (ModContainer mod : loader.getAllMods()) {
            if (mod.getMetadata().getCustomValue("universalcraft:forge") == null && mod.getMetadata().getCustomValue("universalcraft:neoforge") == null) continue;
            for (Path root : mod.getRootPaths()) {
                List<String> names;
                try (Stream<Path> s = Files.walk(root)) {
                    names = s.map(p -> root.relativize(p).toString().replace('\\', '/'))
                            .filter(n -> n.endsWith(".class") && !n.startsWith("META-INF/") && !n.endsWith("-info.class")
                                    && n.contains("/client/") && !n.contains("mixin") && !n.contains("/data/")).toList();
                } catch (IOException e) {
                    continue;
                }
                for (String file : names) {
                    String name = file.substring(0, file.length() - 6).replace('/', '.');
                    try {
                        Class.forName(name, true, cl);
                        inits++;
                    } catch (Throwable e) {
                        Throwable deepest = e;
                        while (deepest.getCause() != null && deepest.getCause() != deepest) deepest = deepest.getCause();
                        String text = name + ": static initialiser: " + first(String.valueOf(deepest));
                        bad.add(needsInstance(String.valueOf(deepest)) ? text + INSTANCE : text);
                    }
                }
            }
        }
        for (int i = 0; i < bad.size(); i++) if (needsInstance(bad.get(i)) && !bad.get(i).contains(INSTANCE)) bad.set(i, bad.get(i) + INSTANCE);
        Main.log("dry run deep: " + inits + " client classes initialised");
    }

    private static Class<?> type(String key) {
        return key.equals("main") ? ModInitializer.class : key.equals("client") ? ClientModInitializer.class : DedicatedServerModInitializer.class;
    }

    /** Every class of a converted mod that cannot be linked because a game or loader class is gone, or fails to verify. */
    private static void linkAll(FabricLoaderImpl loader, UcClassLoader cl, List<String> bad) {
        Map<String, List<String>> missing = new TreeMap<>();
        int classes = 0;
        for (ModContainer mod : loader.getAllMods()) {
            if (mod.getMetadata().getCustomValue("universalcraft:forge") == null && mod.getMetadata().getCustomValue("universalcraft:neoforge") == null) continue;
            for (Path root : mod.getRootPaths()) {
                List<String> names;
                try (Stream<Path> s = Files.walk(root)) {
                    names = s.map(p -> root.relativize(p).toString().replace('\\', '/'))
                            .filter(n -> n.endsWith(".class") && !n.startsWith("META-INF/") && !n.endsWith("-info.class")).toList();
                } catch (IOException e) {
                    bad.add("cannot read " + mod.getMetadata().getId() + ": " + e);
                    continue;
                }
                for (String file : names) {
                    String name = file.substring(0, file.length() - 6).replace('/', '.');
                    classes++;
                    try {
                        Class<?> c = Class.forName(name, false, cl);
                        c.getDeclaredMethods();
                        c.getDeclaredFields();
                        c.getDeclaredConstructors();
                    } catch (Throwable e) {
                        String gone = gameClass(e);
                        if (gone != null) missing.computeIfAbsent(gone, k -> new ArrayList<>()).add(name);
                        else if (e instanceof VerifyError || e instanceof ClassFormatError || e instanceof IncompatibleClassChangeError) {
                            boolean datagen = dataGenerator(cl, name);
                            bad.add(name + ": " + e.getClass().getSimpleName() + ": " + first(String.valueOf(e.getMessage())) + (datagen ? DATAGEN : ""));
                        } // other causes: mixin classes, and optional support for mods that are not installed
                    }
                }
            }
        }
        missing.forEach((gone, users) -> bad.add("missing class " + gone + " stops " + users.size() + " class(es) from linking, first " + users.get(0)));
        Main.log("dry run deep: " + classes + " mod classes checked");
    }

    private static boolean dataGenerator(ClassLoader cl, String name) {
        try {
            for (Class<?> c = Class.forName(name, false, cl).getSuperclass(); c != null; c = c.getSuperclass()) {
                String s = c.getName();
                if (s.startsWith("net.minecraft.data.") || s.startsWith("net.minecraftforge.client.model.generators.") || s.startsWith("net.minecraftforge.common.data.")) return true;
            }
        } catch (Throwable e) {
            // not one that can be told
        }
        return false;
    }

    private static String gameClass(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (!(t instanceof NoClassDefFoundError || t instanceof ClassNotFoundException) || t.getMessage() == null) continue;
            String name = t.getMessage().replace('.', '/');
            if (name.startsWith("net/minecraft/") || name.startsWith("com/mojang/") || name.startsWith("net/minecraftforge/") || name.startsWith("net/neoforged/")) return name;
        }
        return null;
    }

    private static String first(String s) {
        int line = s.indexOf('\n');
        return line < 0 ? s : s.substring(0, line);
    }

    private static boolean needsInstance(String text) {
        return text.contains("net.minecraft.client.Minecraft") && text.contains("is null");
    }

    /** The whole cause chain, and where the deepest cause was thrown. */
    private static String chain(Throwable e) {
        StringBuilder sb = new StringBuilder();
        Throwable root = e;
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            sb.append("\n    ").append(first(String.valueOf(t)));
            root = t;
        }
        StackTraceElement[] trace = root.getStackTrace();
        for (int i = 0; i < Math.min(8, trace.length); i++) sb.append("\n      at ").append(trace[i]);
        String out = sb.toString();
        return needsInstance(out) ? out + INSTANCE : out;
    }

    private static boolean link(ClassLoader cl, String name, List<String> bad) {
        try {
            Class.forName(name, false, cl).getDeclaredMethods(); // forces linking
            return true;
        } catch (Throwable e) {
            bad.add(name + ": " + e);
            return false;
        }
    }
}
