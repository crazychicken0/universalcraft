package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's elytra hooks: a chest item overriding canElytraFly lets the entity glide (canGlide, which
 * Player.tryToStartFallFlying asks too), and while it glides on such an item, elytraFlightTick is asked each tick
 * instead of the game's glider upkeep (the game would damage a glider component the item lacks). The game's own
 * gliders keep their path.
 */
@Mixin(LivingEntity.class)
abstract class T16GlideMixin extends Entity {
    @Shadow protected int fallFlyTicks;

    T16GlideMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "canGlide", at = @At("RETURN"), cancellable = true)
    private void universalcraft$forgeCanGlide(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && T16Hooks.forgeGlider((LivingEntity) (Object) this) != null) cir.setReturnValue(true);
    }

    @Inject(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canGlide()Z"), cancellable = true)
    private void universalcraft$forgeFlightTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack chest = T16Hooks.forgeGlider(self);
        if (chest == null) return;
        // Forge asked it only while the flag is set; otherwise the game's upkeep has nothing to do for this item.
        if (self.isFallFlying() && !T16Hooks.item(chest.getItem()).elytraFlightTick(chest, self, fallFlyTicks)) setSharedFlag(7, false);
        ci.cancel();
    }
}
