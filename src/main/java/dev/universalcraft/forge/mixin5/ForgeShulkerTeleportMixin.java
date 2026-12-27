package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's EntityTeleportEvent.EnderEntity for a shulker: once it has found a free place with a surface to attach to.
 * Cancelling leaves it where it is; a new target is where it moves to, as in Forge (which does not check it again).
 */
@Mixin(Shulker.class)
abstract class ForgeShulkerTeleportMixin {
    @WrapOperation(method = "teleportSomewhere", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Shulker;findAttachableSurface(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Direction;"))
    private Direction universalcraft$enderTeleport(Shulker self, BlockPos pos, Operation<Direction> original, @Local(ordinal = 1) LocalRef<BlockPos> target) {
        Direction face = original.call(self, pos);
        if (face == null) return null;
        EntityTeleportEvent.EnderEntity event = ForgeEventFactory.onEnderTeleport(self, pos.getX(), pos.getY(), pos.getZ());
        if (event.isCanceled()) return null;
        target.set(BlockPos.containing(event.getTargetX(), event.getTargetY(), event.getTargetZ()));
        return face;
    }
}
