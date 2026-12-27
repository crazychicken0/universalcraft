package dev.universalcraft.forge.mixin17;

import dev.universalcraft.forge.T17Bounce;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's Block.updateEntityMovementAfterFallOn with its default, for a mod that calls it (T17Bounce): the vertical
 * movement stops, or bounces by the block's restitution (slime blocks, beds), which 1.20.1 did in their overrides.
 */
@Mixin(Block.class)
abstract class T17BlockFallOnMixin implements T17Bounce.FallOnHooks {
    @Override
    public void universalcraft$updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        float bounce = ((Block) (Object) this).getBounceRestitution();
        if (motion.y < 0 && bounce > 0 && !entity.isSuppressingBounce()) {
            entity.setDeltaMovement(motion.x, -motion.y * bounce * (entity instanceof LivingEntity ? 1.0 : 0.8), motion.z);
        } else {
            entity.setDeltaMovement(motion.x, 0, motion.z);
        }
    }
}
