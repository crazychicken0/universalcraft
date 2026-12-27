package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Forge's EntityTeleportEvent.EnderPearl: when a player's pearl lands, before anything happens to the player.
 * Cancelling skips all of it (the endermite, the teleport, the damage); otherwise the player goes to the event's
 * target and takes its damage.
 */
@Mixin(ThrownEnderpearl.class)
abstract class ForgeEnderPearlMixin {
    @Unique private float universalcraft$pearlDamage = 5.0F;

    @WrapOperation(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isAcceptingMessages()Z"))
    private boolean universalcraft$pearlLand(ServerGamePacketListenerImpl connection, Operation<Boolean> original,
                                             @Local(argsOnly = true) HitResult hit, @Local ServerPlayer player, @Local LocalRef<Vec3> target) {
        if (!original.call(connection)) return false;
        Vec3 at = target.get();
        EntityTeleportEvent.EnderPearl event = ForgeEventFactory.onEnderPearlLand(player, at.x, at.y, at.z, (ThrownEnderpearl) (Object) this, 5.0F, hit);
        if (event.isCanceled()) return false;
        target.set(new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ()));
        universalcraft$pearlDamage = event.getAttackDamage();
        return true;
    }

    @ModifyConstant(method = "onHit", constant = @Constant(floatValue = 5.0F))
    private float universalcraft$pearlDamage(float damage) {
        return universalcraft$pearlDamage;
    }
}
