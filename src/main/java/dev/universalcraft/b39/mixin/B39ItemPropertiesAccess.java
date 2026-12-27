package dev.universalcraft.b39.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Item.Properties.class)
public interface B39ItemPropertiesAccess {
    @Accessor("id")
    ResourceKey<Item> universalcraft$id();
}
