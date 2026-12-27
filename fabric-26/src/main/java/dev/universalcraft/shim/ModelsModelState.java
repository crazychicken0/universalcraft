package dev.universalcraft.shim;

import com.mojang.math.Transformation;

/**
 * ModelState of mods made before 1.21.2: a rotation and whether textures stay locked to the world. 26.4's ModelState,
 * under the same number, has face transformation matrices instead.
 */
public interface ModelsModelState {
    /**
     * The rotation, getRotation before 1.21.2. A converted mod calls and overrides it under this name, the one its
     * lineage has in 26.4, so this is the method that counts.
     */
    default Transformation transformation() {
        return Transformation.IDENTITY;
    }

    /** The old name, for code that kept it. */
    default Transformation getRotation() {
        return transformation();
    }

    default boolean isUvLocked() {
        return false;
    }

    /** A state of a given rotation. */
    static ModelsModelState of(Transformation rotation, boolean uvLocked) {
        return new ModelsModelState() {
            @Override
            public Transformation transformation() {
                return rotation;
            }

            @Override
            public boolean isUvLocked() {
                return uvLocked;
            }
        };
    }
}
