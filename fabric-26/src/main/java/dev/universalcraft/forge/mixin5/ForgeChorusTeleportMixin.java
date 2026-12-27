package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's EntityTeleportEvent.ChorusFruit, for each place chorus fruit (any random-teleport consume effect) tries (copy for 26.4).
 * Forge stopped trying when it was cancelled; here the remaining tries do nothing, so the effect fails all the same.
 */
@Mixin(TeleportRandomlyConsumeEffect.class)
abstract class ForgeChorusTeleportMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZLnet/minecraft/tags/TagKey;)Z"))
    private boolean universalcraft$chorusTeleport(LivingEntity entity, double x, double y, double z, boolean particles, TagKey<Block> notOnto, Operation<Boolean> original,
                                                  @Share("cancelled") LocalBooleanRef cancelled) {
        if (cancelled.get()) return false;
        EntityTeleportEvent.ChorusFruit event = ForgeEventFactory.onChorusFruitTeleport(entity, x, y, z);
        if (event.isCanceled()) {
            cancelled.set(true);
            return false;
        }
        return original.call(entity, event.getTargetX(), event.getTargetY(), event.getTargetZ(), particles, notOnto);
    }
}
