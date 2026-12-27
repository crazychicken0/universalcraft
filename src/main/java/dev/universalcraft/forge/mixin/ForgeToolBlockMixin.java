package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Block.getToolModifiedState with Forge's vanilla conversions; converted mods' blocks override it. */
@Mixin(Block.class)
abstract class ForgeToolBlockMixin implements ForgeTools.BlockAccess {
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction toolAction, boolean simulate) {
        return ForgeTools.defaultModifiedState(state, context, toolAction, simulate);
    }
}