package dev.universalcraft.backend.mixin;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MoveToBlockGoal.class)
public interface U1MoveGoalAccessor {
    @Accessor("mob")
    PathfinderMob universalcraft$mob();
}
