package dev.universalcraft.mixin.forge50;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's Enchantment.canApplyAtEnchantingTable, which the enchanting table asks, so that a mod's change of it holds. */
@Mixin(Enchantment.class)
public abstract class ForgeEnchantingMixin {
    @Shadow
    public abstract Enchantment.EnchantmentDefinition definition();

    @Shadow
    public abstract boolean isSupportedItem(ItemStack item);

    public boolean canApplyAtEnchantingTable(ItemStack item) {
        return isSupportedItem(item) && (definition().primaryItems().isEmpty() || item.is(definition().primaryItems().get()));
    }

    @Inject(method = "isPrimaryItem", at = @At("HEAD"), cancellable = true)
    private void uc$primaryItem(ItemStack item, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(canApplyAtEnchantingTable(item));
    }
}