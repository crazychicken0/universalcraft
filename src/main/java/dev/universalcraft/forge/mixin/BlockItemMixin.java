package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Block items used to be named after their block; now that has to be asked for. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static Item.Properties universalcraft$nameAfterBlock(Item.Properties properties) {
        // Only noted, not set on the properties: the mod may share them with items that are not blocks.
        if (ForgeRegistration.current(Registries.ITEM) != null) ForgeRegistration.blockItem();
        return properties;
    }
}
