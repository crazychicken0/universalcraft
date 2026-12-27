package dev.universalcraft.world.mixin15;

import dev.universalcraft.world.T15ItemHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

/** tinkers15: Block.appendHoverText of 1.20.1, which old blocks override; the game's own added nothing. */
@Mixin(Block.class)
abstract class T15BlockMixin implements T15ItemHooks.BlockTooltips {
    @Override
    public void universalcraft$appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
    }
}
