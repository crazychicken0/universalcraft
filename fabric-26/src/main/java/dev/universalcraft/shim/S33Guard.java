package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A renderer of a converted mod that throws is logged once and skipped, instead of closing the game. Only classes of
 * converted mods are guarded: a failure of the game's own code, or of a mod made for this version, stays what it is.
 */
public final class S33Guard {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();

    private static final ClassValue<Boolean> CONVERTED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            String path = type.getName().replace('.', '/');
            int lambda = path.indexOf("$$Lambda");
            if (lambda >= 0) path = path.substring(0, lambda);
            path += ".class";
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                if (mod.getMetadata().containsCustomValue("universalcraft:source") && mod.findPath(path).isPresent()) return true;
            }
            return false;
        }
    };

    /** The state of an entity whose converted renderer failed to make one: nothing is drawn for it. */
    public static final class Skipped extends EntityRenderState {
    }

    private S33Guard() {
    }

    public static boolean converted(Object o) {
        return o != null && CONVERTED.get(o.getClass());
    }

    /** Logs the failure of one class at one job, once. Running out of memory is not a mod's failure. */
    public static void failed(String job, Object what, Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) if (c instanceof OutOfMemoryError e) throw e;
        if (SAID.add(job + " " + what.getClass().getName())) {
            LOG.error("UniversalCraft: the {} of {} failed; it is skipped (logged once)", job, what.getClass().getName(), t);
        }
    }

    /** A copy of the top of a pose stack, so that a renderer that fails between push and pop leaves the game's alone. */
    public static PoseStack copy(PoseStack pose) {
        PoseStack own = new PoseStack();
        own.last().set(pose.last());
        return own;
    }
}