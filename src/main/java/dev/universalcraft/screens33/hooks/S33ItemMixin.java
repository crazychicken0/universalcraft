package dev.universalcraft.screens33.hooks;

import dev.universalcraft.shim.S33ItemAnswers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** screens33: the components' answers, which a mod item's super call reaches. */
@Mixin(Item.class)
abstract class S33ItemMixin implements S33ItemAnswers {
    @Override
    public int universalcraft$enchantmentValue() {
        return S33ItemAnswers.enchantmentComponent((Item) (Object) this);
    }

    @Override
    public boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair) {
        return S33ItemAnswers.repairComponent(stack, repair);
    }
}