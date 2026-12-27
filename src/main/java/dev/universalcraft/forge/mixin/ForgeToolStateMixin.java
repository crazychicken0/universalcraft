package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockState.getToolModifiedState, which asks the block. */
@Mixin(BlockState.class)
abstract class ForgeToolStateMixin implements ForgeTools.StateAccess {
    @Override
    public BlockState getToolModifiedState(UseOnContext context, ToolAction toolAction, boolean simulate) {
        BlockState self = (BlockState) (Object) this;
        return ((ForgeTools.BlockAccess) self.getBlock()).getToolModifiedState(self, context, toolAction, simulate);
    }
}