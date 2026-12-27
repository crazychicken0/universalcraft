package dev.universalcraft.forge.mixin7;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's LivingGetProjectileEvent: whatever ammunition the game picks for a weapon goes through it. */
@Mixin({LivingEntity.class, Player.class, Monster.class})
abstract class T7ProjectileMixin {
    @Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
    private void universalcraft$getProjectile(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        cir.setReturnValue(ForgeHooks.getProjectile((LivingEntity) (Object) this, weapon, cir.getReturnValue()));
    }
}