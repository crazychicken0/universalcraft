package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldItemParts;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers whether durability was set, which 1.20.1's Properties.defaultDurability asks. */
@Mixin(Item.Properties.class)
abstract class OldItemPropertiesMixin implements OldItemParts.PropertiesAccess {
    @Unique
    private boolean universalcraft$durability;

    @Inject(method = "durability", at = @At("HEAD"))
    private void universalcraft$durabilitySet(int durability, CallbackInfoReturnable<Item.Properties> info) {
        universalcraft$durability = true;
    }

    @Override
    public void universalcraft$setDurability() {
        universalcraft$durability = true;
    }

    @Override
    public boolean universalcraft$hasDurability() {
        return universalcraft$durability;
    }
}
