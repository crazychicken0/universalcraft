package dev.universalcraft.legacy;

import net.minecraft.world.InteractionResult;

public class ActionResult<T> {
    public final InteractionResult type;
    public final T result;

    public ActionResult(InteractionResult type, T result) {
        this.type = type;
        this.result = result;
    }
}
