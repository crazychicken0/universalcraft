package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeCaps;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Forge's ItemStack.getCapability. Forge makes a stack's capabilities when the stack is made and copies them with it;
 * here they are made from the item on first use, and a copied stack makes its own.
 */
@Mixin(ItemStack.class)
abstract class ItemStackCapsMixin implements ICapabilityProvider, ForgeCaps.StackAccess {
    @Unique
    private ICapabilityProvider universalcraft$caps;
    @Unique
    private boolean universalcraft$capsMade;

    @Override
    public ICapabilityProvider universalcraft$capabilities() {
        if (!universalcraft$capsMade) {
            universalcraft$capsMade = true;
            ItemStack self = (ItemStack) (Object) this;
            universalcraft$caps = dev.universalcraft.forge.ForgeAttachedCaps.forStack(self, ((ForgeCaps.ItemAccess) self.getItem()).initCapabilities(self, null));
        }
        return universalcraft$caps;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return ForgeCaps.item((ItemStack) (Object) this, cap, side);
    }
}
