package dev.universalcraft.world.mixin15;

import dev.universalcraft.shim.WorldItems;
import dev.universalcraft.world.T15ItemHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * tinkers15: Item.getRarity(ItemStack) of 1.20.1, which old items override (the default is 1.20.1's), and the block's
 * own tooltip lines, which 1.20.1's BlockItem.appendHoverText added after the item's by calling
 * Block.appendHoverText; only blocks that override it (converted mods' blocks) are asked.
 */
@Mixin(Item.class)
abstract class T15ItemMixin implements T15ItemHooks.Rarities {
    @Override
    public Rarity universalcraft$getRarity(ItemStack stack) {
        return T15ItemHooks.defaultRarity(stack);
    }

    @Inject(method = "appendHoverText", at = @At("TAIL"))
    private void universalcraft$blockHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                               Consumer<Component> out, TooltipFlag flag, CallbackInfo ci) {
        if (!((Object) this instanceof BlockItem item)) return;
        Block block = item.getBlock();
        if (!T15ItemHooks.overrides(block.getClass(), "universalcraft$appendHoverText", Block.class,
                ItemStack.class, BlockGetter.class, List.class, TooltipFlag.class)) return;
        List<Component> lines = new ArrayList<>();
        ((T15ItemHooks.BlockTooltips) block).universalcraft$appendHoverText(stack, WorldItems.tooltipLevel(context), lines, flag);
        lines.forEach(out);
    }
}
