package dev.universalcraft.forge.mixin17;

import dev.universalcraft.forge.T17Bounce;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's Entity.move asked the block under the entity (the state the game passes here, from getOnPosLegacy) for
 * updateEntityMovementAfterFallOn after a vertical collision. For a block whose class overrides it, the game's
 * restitution keeps its horizontal result, the vertical speed is put back to what it was before the collision and the
 * block's own method decides it, as in 1.20.1 (T17Bounce).
 */
@Mixin(Entity.class)
abstract class T17EntityBounceMixin {
    @Unique
    private double universalcraft$fallOnSpeedY;

    @Inject(method = "restituteMovementAfterCollisions", at = @At("HEAD"))
    private void universalcraft$beforeRestitution(BlockState state, boolean xCollision, boolean zCollision, Vec3 movement, CallbackInfo ci) {
        universalcraft$fallOnSpeedY = ((Entity) (Object) this).getDeltaMovement().y;
    }

    @Inject(method = "restituteMovementAfterCollisions", at = @At("TAIL"))
    private void universalcraft$afterRestitution(BlockState state, boolean xCollision, boolean zCollision, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!self.verticalCollision) return;
        Block block = state.getBlock();
        if (!T17Bounce.overrides(block)) return;
        Vec3 now = self.getDeltaMovement();
        self.setDeltaMovement(now.x, universalcraft$fallOnSpeedY, now.z);
        ((T17Bounce.FallOnHooks) block).universalcraft$updateEntityMovementAfterFallOn(self.level(), self);
    }
}
