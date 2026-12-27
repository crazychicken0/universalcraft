package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import dev.universalcraft.shim.OldItemFields;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's ItemStack.getMaxStackSize, which asks the item. On 26.4 the method is a default of ItemInstance, so the
 * stack gets its own, with the same body.
 */
@Mixin(ItemStack.class)
abstract class ForgeStackSizeMixin {
    public int getMaxStackSize() {
        ItemStack self = (ItemStack) (Object) this;
        Item item = self.getItem();
        if (ForgeItemHooks.overrides(item, "getMaxStackSize", ItemStack.class)) return ForgeItemHooks.item(item).getMaxStackSize(self);
        int size = self.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
        // A size a mod set on the item holds for every stack that has no size of its own.
        Integer given = OldItemFields.stackSize(item);
        return given != null && size == item.getDefaultMaxStackSize() ? given : size;
    }
}