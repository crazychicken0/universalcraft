package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeCaps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Item.initCapabilities, which converted mods' items override; asked once per stack, when first needed. */
@Mixin(Item.class)
abstract class ItemCapsMixin implements ForgeCaps.ItemAccess {
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
        return ForgeCaps.defaultItemCapabilities(stack);
    }
}
