package dev.universalcraft.forge.mixin4;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The horse's inventory, which Forge offered as its item handler. */
@Mixin(AbstractHorse.class)
public interface ForgeHorseInventoryAccessor {
    @Accessor("inventory")
    SimpleContainer universalcraft$inventory();
}