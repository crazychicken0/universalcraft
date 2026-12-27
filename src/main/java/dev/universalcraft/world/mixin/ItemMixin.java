package dev.universalcraft.world.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** The inventory tick of before 1.21.5, on both sides and with the slot; overridden by old items. */
@Mixin(Item.class)
abstract class ItemMixin implements dev.universalcraft.world.OldItem {
    @Override
    public void universalcraft$inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
    }
}
