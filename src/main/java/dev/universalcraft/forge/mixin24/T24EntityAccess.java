package dev.universalcraft.forge.mixin24;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** tinkers24: what a mod's own tick calls to have the blocks it is in act on it. */
@Mixin(Entity.class)
public interface T24EntityAccess {
    @Invoker("applyEffectsFromBlocks")
    void universalcraft$applyEffectsFromBlocks();
}