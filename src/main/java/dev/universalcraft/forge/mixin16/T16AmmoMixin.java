package dev.universalcraft.forge.mixin16;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.T16Hooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's BowItem asked the arrow item isInfinite; the game's ammo count for a bow now goes through it (T16Hooks.ammoUse). */
@Mixin(ProjectileWeaponItem.class)
abstract class T16AmmoMixin {
    @WrapOperation(method = "useAmmo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processAmmoUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;I)I"))
    private static int universalcraft$forgeInfinite(ServerLevel level, ItemStack weapon, ItemStack ammo, int count, Operation<Integer> original,
                                                   @Local(argsOnly = true) LivingEntity shooter) {
        return T16Hooks.ammoUse(weapon, ammo, shooter, original.call(level, weapon, ammo, count));
    }
}
