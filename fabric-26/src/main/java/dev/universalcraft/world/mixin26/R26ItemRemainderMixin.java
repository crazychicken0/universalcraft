package dev.universalcraft.world.mixin26;

import dev.universalcraft.world.R26ItemLoads;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/** Exposes 26.4's crafting remainder template to the shim for pre-26.4 mods. */
@Mixin(Item.class)
abstract class R26ItemRemainderMixin implements R26ItemLoads.CraftingRemainder {
    @Shadow @Final @Mutable private ItemStackTemplate craftingRemainingItem;

    @Override
    public Item universalcraft$craftingRemainingItem() {
        return craftingRemainingItem == null ? null : craftingRemainingItem.item().value();
    }

    @Override
    public void universalcraft$craftingRemainingItem(Item item) {
        craftingRemainingItem = item == null ? null : new ItemStackTemplate(item);
    }
}
