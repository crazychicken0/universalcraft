package dev.universalcraft.recipes26.mixin;

import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** recipes26: binds a read recipe into the registry holder of its placeholder (R26Recipes). */
@Mixin(Holder.Reference.class)
public interface R26HolderAccess {
    @Invoker("bindValue")
    void universalcraft$bindValue(Object value);
}
