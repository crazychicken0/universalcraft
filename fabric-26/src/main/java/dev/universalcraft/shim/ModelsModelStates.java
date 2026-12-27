package dev.universalcraft.shim;

import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Between the old ModelState and 26.4's. */
public final class ModelsModelStates {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<Identifier> WARNED = ConcurrentHashMap.newKeySet();

    private ModelsModelStates() {}

    /**
     * A 26.4 state as the old kind. The rotation is the same; textures are locked when 26.4 turns them on some face,
     * which it does only for a variant marked "uvlock" (with no rotation there is nothing to turn either way).
     */
    public record From26(ModelState state) implements ModelsModelState {
        @Override
        public Transformation transformation() {
            return state.transformation();
        }

        @Override
        public boolean isUvLocked() {
            for (Direction d : Direction.values()) if (state.inverseFaceTransformation(d) != ModelState.NO_TRANSFORM) return true;
            return false;
        }
    }

    public static ModelsModelState of(ModelState state) {
        return state == null ? ModelsModelState.of(Transformation.IDENTITY, false) : new From26(state);
    }

    /** An old state as 26.4's: the rotation, and textures locked as 26.4 locks them for that rotation if asked. */
    public static ModelState to26(ModelsModelState state) {
        if (state instanceof From26 s) return s.state();
        Transformation rotation = state.transformation();
        boolean locked = state.isUvLocked();
        return new ModelState() {
            @Override
            public Transformation transformation() {
                return rotation;
            }

            @Override
            public org.joml.Matrix4fc faceTransformation(Direction face) {
                var m = locked ? ModelsFaceBakery.uvLockMatrix(state, face, null) : null;
                return m == null ? NO_TRANSFORM : m.invert(new org.joml.Matrix4f());
            }

            @Override
            public org.joml.Matrix4fc inverseFaceTransformation(Direction face) {
                var m = locked ? ModelsFaceBakery.uvLockMatrix(state, face, null) : null;
                return m == null ? NO_TRANSFORM : m;
            }
        };
    }

    /** Textures locked under a rotation that is no quarter turn: 26.4 has no way to turn them, so they are not turned. */
    static void warnUnlockable(Identifier model) {
        if (model == null || WARNED.add(model)) LOG.warn("Model {} locks its textures under a rotation that is not a quarter turn; they are left unturned", model);
    }
}
