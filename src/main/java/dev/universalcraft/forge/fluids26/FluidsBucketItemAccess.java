package dev.universalcraft.forge.fluids26;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What Forge's supplier-made BucketItem (FluidsBucketItem) needs to take its fluid late. */
@Mixin(BucketItem.class)
public interface FluidsBucketItemAccess {
    @Mutable
    @Accessor("content")
    void universalcraft$setContent(Fluid fluid);
}
