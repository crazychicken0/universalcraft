package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Item.canPerformAction, with Forge's answers for vanilla tools; converted mods' items override it. */
@Mixin(Item.class)
abstract class ForgeToolItemMixin implements ForgeTools.ItemAccess {
    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return ForgeTools.defaultActions(stack).contains(toolAction);
    }
}