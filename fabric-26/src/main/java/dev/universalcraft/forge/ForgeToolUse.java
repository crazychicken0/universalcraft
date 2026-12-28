package dev.universalcraft.forge;

import net.minecraft.world.InteractionResult;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.level.BlockEvent;

/** Posts BlockToolModificationEvent for a tool used on a block, and does what its listeners decided. */
public final class ForgeToolUse {
    private ForgeToolUse() {
    }

    /** The result when a listener stopped the tool or chose the block itself; null to let the game go on. */
    public static InteractionResult post(ItemStack tool, UseOnContext context) {
        ToolAction[] actions;
        if (tool.is(ItemTags.AXES)) actions = new ToolAction[]{ToolActions.AXE_STRIP, ToolActions.AXE_SCRAPE, ToolActions.AXE_WAX_OFF};
        else if (tool.is(ItemTags.HOES)) actions = new ToolAction[]{ToolActions.HOE_TILL};
        else if (tool.is(ItemTags.SHOVELS)) actions = new ToolAction[]{ToolActions.SHOVEL_FLATTEN};
        else return null;
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        for (ToolAction action : actions) {
            BlockEvent.BlockToolModificationEvent event = new BlockEvent.BlockToolModificationEvent(state, context, action, false);
            if (MinecraftForge.EVENT_BUS.post(event)) return InteractionResult.PASS;
            BlockState chosen = event.getFinalState();
            if (chosen == null || chosen == state) continue;
            level.setBlock(context.getClickedPos(), chosen, 11);
            level.gameEvent(GameEvent.BLOCK_CHANGE, context.getClickedPos(), GameEvent.Context.of(context.getPlayer(), chosen));
            if (context.getPlayer() != null) context.getItemInHand().hurtAndBreak(1, context.getPlayer(), context.getHand());
            return InteractionResult.SUCCESS;
        }
        return null;
    }
}