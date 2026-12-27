package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldArrows;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Lets OldArrows set an arrow's pickup stack, as old mods set ThrownTrident.tridentItem. */
@Mixin(AbstractArrow.class)
abstract class OldArrowPickupMixin implements OldArrows.PickupAccess {
    @Shadow
    protected abstract void setPickupItemStack(ItemStack stack);

    @Override
    public void universalcraft$setPickupItemStack(ItemStack stack) {
        setPickupItemStack(stack);
    }
}