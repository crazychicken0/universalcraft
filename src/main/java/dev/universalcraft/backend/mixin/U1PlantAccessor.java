package dev.universalcraft.backend.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.GrowingPlantBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Which way a vine or kelp head grows. */
@Mixin(GrowingPlantBlock.class)
public interface U1PlantAccessor {
    @Accessor("growthDirection")
    Direction universalcraft$growthDirection();
}