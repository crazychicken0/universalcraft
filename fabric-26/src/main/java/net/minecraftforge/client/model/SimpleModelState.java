package net.minecraftforge.client.model;

import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsModelState;

/** Forge's model state of a fixed rotation. */
public final class SimpleModelState implements ModelsModelState {
    private final Transformation transformation;
    private final boolean uvLocked;

    public SimpleModelState(Transformation transformation, boolean uvLocked) {
        this.transformation = transformation;
        this.uvLocked = uvLocked;
    }

    public SimpleModelState(Transformation transformation) {
        this(transformation, false);
    }

    @Override
    public Transformation transformation() {
        return transformation;
    }

    @Override
    public boolean isUvLocked() {
        return uvLocked;
    }
}
