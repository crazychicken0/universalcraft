package dev.universalcraft.forge.mixin8;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's ShieldBlockEvent as a living entity blocks with the item it holds up: the blocked damage listeners settle
 * on is the one blocked; cancelling blocks nothing (no item damage, no shield knockback). 1.21.10 (26.4 has a copy).
 */
@Mixin(LivingEntity.class)
abstract class T8ShieldMixin {
    @Unique private ShieldBlockEvent universalcraft$shield;

    @Inject(method = "applyItemBlocking", at = @At("HEAD"))
    private void universalcraft$start(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        universalcraft$shield = null;
    }

    @Redirect(method = "applyItemBlocking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/BlocksAttacks;resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)F"))
    private float universalcraft$blocked(BlocksAttacks blocks, DamageSource source, float amount, double angle) {
        float blocked = blocks.resolveBlockedDamage(source, amount, angle);
        ShieldBlockEvent event = ForgeHooks.onShieldBlock((LivingEntity) (Object) this, source, blocked);
        universalcraft$shield = event;
        return event.isCanceled() ? 0 : event.getBlockedDamage();
    }

    @Redirect(method = "applyItemBlocking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/BlocksAttacks;hurtBlockingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;F)V"))
    private void universalcraft$hurtShield(BlocksAttacks blocks, Level level, ItemStack stack, LivingEntity holder, InteractionHand hand, float damage) {
        ShieldBlockEvent event = universalcraft$shield;
        if (event != null && (event.isCanceled() || !event.shieldTakesDamage())) return;
        blocks.hurtBlockingItem(level, stack, holder, hand, damage);
    }

    @Redirect(method = "applyItemBlocking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;blockUsingItem(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void universalcraft$blockUsing(LivingEntity self, ServerLevel level, LivingEntity attacker) {
        ShieldBlockEvent event = universalcraft$shield;
        if (event != null && event.isCanceled()) return;
        ((T8ShieldAccess) self).universalcraft$blockUsingItem(level, attacker);
    }
}