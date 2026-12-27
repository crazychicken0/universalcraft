package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Gives items of converted Forge mods the id they are being registered under. Old mods often share one Properties.
 * The 26.4 constructor reads the properties' fields directly, so they have to be right before it starts.
 */
@Mixin(Item.class)
abstract class ItemPropertiesMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static Item.Properties universalcraft$useRegisteredId(Item.Properties properties) {
        ResourceKey<Item> current = ForgeRegistration.current(Registries.ITEM);
        if (current == null) return properties;
        properties.setId(current);
        return ForgeRegistration.takeBlockItem() ? properties.useBlockDescriptionPrefix() : properties.useItemDescriptionPrefix();
    }
}