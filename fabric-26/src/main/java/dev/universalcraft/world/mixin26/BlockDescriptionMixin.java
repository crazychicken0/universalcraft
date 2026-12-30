package dev.universalcraft.world.mixin26;

import dev.universalcraft.world.BlockDescriptionAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockBehaviour.class)
public abstract class BlockDescriptionMixin implements BlockDescriptionAccess {
    @Override
    @Mutable
    @Final
    @Accessor("descriptionId")
    public abstract void universalcraft$setDescriptionId(String descriptionId);
}
