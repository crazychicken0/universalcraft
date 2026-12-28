package dev.universalcraft.backend;

import dev.universalcraft.api.UMod;
import dev.universalcraft.forge.StartFailures;
import dev.universalcraft.nativemod.NativeJar;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Starts the mods written for UniversalCraft, each after the ones it depends on. A mod whose start class or
 * dependencies cannot be had is left out with one line; a mod that throws in {@code start} stops the game, as a
 * converted mod does.
 */
public final class NativeStart implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    private final Map<String, CustomValue.CvObject> mods = new TreeMap<>();
    /** Whether each mod looked at so far was started; absent while its dependencies are being started. */
    private final Map<String, Boolean> started = new LinkedHashMap<>();
    private final java.util.Set<String> visiting = new java.util.HashSet<>();

    @Override
    public void onInitialize() {
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            CustomValue v = m.getMetadata().getCustomValue(NativeJar.CUSTOM);
            if (v != null) mods.put(m.getMetadata().getId(), v.getAsObject());
        }
        mods.keySet().forEach(this::start);
    }

    private boolean start(String id) {
        Boolean done = started.get(id);
        if (done != null) return done;
        if (!visiting.add(id)) return true; // mods that depend on each other: neither can go first
        CustomValue.CvObject mod = mods.get(id);
        String file = mod.get("file").getAsString();
        boolean ok = true;
        for (var need : mod.get("depends").getAsObject()) {
            String problem = missing(need.getKey(), need.getValue().getAsString());
            if (problem != null) {
                LOG.error("{}: mod {} {}. It is not started.", file, id, problem);
                ok = false;
                break;
            }
        }
        if (ok) ok = run(id, file, mod.get("main").getAsString());
        started.put(id, ok);
        return ok;
    }

    private String missing(String id, String range) {
        ModContainer found = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (found == null) return "needs the mod " + id + " " + range + ", which is not installed";
        try {
            if (!VersionPredicate.parse(range).test(found.getMetadata().getVersion())) {
                return "needs the mod " + id + " " + range + ", but " + found.getMetadata().getVersion().getFriendlyString() + " is installed";
            }
        } catch (VersionParsingException e) {
            return "has an unreadable version range for " + id + ": " + range;
        }
        if (mods.containsKey(id) && !start(id)) return "needs the mod " + id + ", which did not start";
        return null;
    }

    private boolean run(String id, String file, String main) {
        Class<?> type;
        try {
            type = Class.forName(main, false, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException e) {
            LOG.error("{}: \"main\" names {}, but there is no such class. Mod {} is not started.", file, main, id);
            return false;
        } catch (UnsupportedClassVersionError e) {
            LOG.error("{}: {} is built for a newer Java than this game runs on; build the mod with --release 21. Mod {} is not started.", file, main, id);
            return false;
        }
        if (!UMod.class.isAssignableFrom(type)) {
            LOG.error("{}: \"main\" names {}, which does not implement dev.universalcraft.api.UMod. Mod {} is not started.", file, main, id);
            return false;
        }
        NativeContext context = new NativeContext(id);
        try {
            UMod mod = (UMod) type.getConstructor().newInstance();
            mod.start(context);
        } catch (ReflectiveOperationException | RuntimeException | Error e) {
            Throwable cause = e instanceof java.lang.reflect.InvocationTargetException x ? x.getCause() : e;
            LOG.error("Mod {} ({}) failed to start", id, file, cause);
            if (!StartFailures.deep()) throw new RuntimeException("UniversalCraft mod " + id + " (" + file + ") failed to start: " + cause, cause);
            StartFailures.report(id, "starting", cause);
            return false;
        } finally {
            context.close();
        }
        String name = FabricLoader.getInstance().getModContainer(id).map(m -> m.getMetadata().getName()).orElse("");
        context.creativeTab(name.isBlank() ? id : name);
        LOG.info("Started mod {} from {}", id, file);
        return true;
    }
}
