package dev.universalcraft;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * When a mod was converted although it has problems, a mixin of a converted mod that the game refuses is logged and left
 * out, rather than stopping the game: the static checks cannot find every such one. Other mods' mixins are not touched.
 *
 * <p>Whatever fails or finds no place while the game runs is also written to {@value #FILE}, one line of
 * {@code mod, mixin, what} separated by tabs, which the loader's start-up window shows by mod the next time.
 */
public final class ForcedMixinErrors implements IMixinErrorHandler {
    static final String FILE = ".universalcraft/mixins-skipped.txt";
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    /** Mixin config name of a forced mod -> mod id. */
    private static final Map<String, String> CONFIGS = new ConcurrentHashMap<>();
    /** Mixin package of a forced mod, ending in a dot -> mod id. */
    private static final Map<String, String> PACKAGES = new ConcurrentHashMap<>();
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();
    private static final Pattern NAME = Pattern.compile("\"([^\"]+\\.json)\"");
    private static final Pattern PACKAGE = Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"");
    /** The names Mixin and MixinExtras give the handlers they merge into a target. */
    private static final Pattern HANDLER = Pattern.compile(
            "(?:handler|redirect|modify|localvar|constant|args|wrapOperation|wrapWithCondition|modifyExpressionValue|modifyReturnValue|modifyReceiver)\\$.*");

    /** Whether the mod, or one it is bundled in, was converted although it has problems. */
    private static boolean forced(ModContainer mod) {
        for (ModContainer m = mod; m != null; m = m.getContainingMod().orElse(null)) {
            if (m.getMetadata().containsCustomValue("universalcraft:forced")) return true;
        }
        return false;
    }

    static void register() {
        boolean forced = false;
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            var meta = mod.getMetadata();
            if (!forced(mod)) continue;
            forced = true;
            var file = mod.findPath("fabric.mod.json");
            if (file.isEmpty()) continue;
            try {
                String json = new String(Files.readAllBytes(file.get()), StandardCharsets.UTF_8);
                int at = json.indexOf("\"mixins\"");
                int end = at < 0 ? -1 : json.indexOf(']', at);
                if (end < 0) continue;
                for (Matcher m = NAME.matcher(json.substring(at, end)); m.find(); ) {
                    CONFIGS.put(m.group(1), meta.getId());
                    var config = mod.findPath(m.group(1));
                    if (config.isEmpty()) continue;
                    Matcher p = PACKAGE.matcher(new String(Files.readAllBytes(config.get()), StandardCharsets.UTF_8));
                    if (p.find()) PACKAGES.put(p.group(1) + ".", meta.getId());
                }
            } catch (IOException e) {
                LOG.warn("Could not read the mixins of {}", meta.getId(), e);
            }
        }
        if (!forced) return;
        Mixins.registerErrorHandlerClass(ForcedMixinErrors.class.getName());
        try {
            MixinEnvironment environment = MixinEnvironment.getCurrentEnvironment();
            Extensions extensions = (Extensions) ((IMixinTransformer) environment.getActiveTransformer()).getExtensions();
            extensions.add(new Skipped());
            extensions.select(environment);
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Mixin hooks that find no place will not be listed: {}", e.toString());
        }
    }

    @Override
    public ErrorAction onPrepareError(IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return decide(mixin, action);
    }

    @Override
    public ErrorAction onApplyError(String target, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return decide(mixin, action);
    }

    private static ErrorAction decide(IMixinInfo mixin, ErrorAction action) {
        String mod = mixin == null ? null : CONFIGS.get(mixin.getConfig().getName());
        if (mod == null) return action;
        String name = mixin.getClassName();
        record(mod, name.substring(name.lastIndexOf('.') + 1), "failed");
        return ErrorAction.WARN;
    }

    private static synchronized void record(String mod, String what, String how) {
        if (!SEEN.add(mod + "\t" + what)) return;
        LOG.warn("Mod {}: the mixin {} {}, so what it changes is missing", mod, what, how.equals("failed") ? "failed" : "found no place");
        try {
            Path file = FabricLoader.getInstance().getGameDir().resolve(FILE);
            Files.createDirectories(file.getParent());
            String line = mod + "\t" + what + "\t" + how;
            if (Files.isRegularFile(file) && Files.readAllLines(file, StandardCharsets.UTF_8).contains(line)) return;
            Files.writeString(file, line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOG.warn("Could not note the skipped mixin {}", what, e);
        }
    }

    /**
     * The hooks merged into a class that nothing in it calls: they found no place. As {@code {mixin class, hook}}.
     */
    static List<String[]> unused(ClassNode target) {
        List<String[]> out = new ArrayList<>();
        for (MethodNode m : target.methods) {
            if (m.visibleAnnotations == null || !HANDLER.matcher(m.name).matches()) continue;
            String mixin = null;
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!a.desc.endsWith("/MixinMerged;") || a.values == null) continue;
                int at = a.values.indexOf("mixin");
                if (at >= 0) mixin = (String) a.values.get(at + 1);
            }
            if (mixin != null && !called(target, m)) out.add(new String[] {mixin, m.name.substring(m.name.lastIndexOf('$') + 1)});
        }
        return out;
    }

    private static boolean called(ClassNode target, MethodNode hook) {
        for (MethodNode m : target.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode call && call.name.equals(hook.name) && call.desc.equals(hook.desc) && call.owner.equals(target.name)) {
                    return true;
                }
                if (i instanceof InvokeDynamicInsnNode dynamic) {
                    for (Object arg : dynamic.bsmArgs) {
                        if (arg instanceof Handle h && h.getName().equals(hook.name) && h.getDesc().equals(hook.desc)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static final class Skipped implements IExtension {
        @Override
        public boolean checkActive(MixinEnvironment environment) {
            return true;
        }

        @Override
        public void preApply(ITargetClassContext context) { }

        @Override
        public void postApply(ITargetClassContext context) {
            for (String[] hook : unused(context.getClassNode())) {
                PACKAGES.forEach((prefix, mod) -> {
                    if (hook[0].startsWith(prefix)) record(mod, hook[0].substring(hook[0].lastIndexOf('.') + 1) + "." + hook[1], "skipped");
                });
            }
        }

        @Override
        public void export(MixinEnvironment environment, String name, boolean force, ClassNode node) { }
    }
}
