package dev.universalcraft.backend;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.universalcraft.api.UBlockPlaceEvent;
import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlacedBlock;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The block place event. As Forge does, the blocks an item's use changes are noted, the listeners asked afterwards, and
 * on cancelling the old blocks and the item are put back. (Forge holds back neighbour updates until then; here they
 * have already happened.)
 */
public final class Placement {
    private record Before(BlockState state, int flags) { }

    /** The level whose block changes are being noted, or null. */
    private static volatile Level capturing;
    private static final Map<BlockPos, Before> changes = new LinkedHashMap<>();

    private Placement() { }

    /** From Level.setBlock, before the change. */
    public static void changing(Level level, BlockPos pos, BlockState to, int flags) {
        if (capturing != level || changes.containsKey(pos)) return;
        BlockState from = level.getBlockState(pos);
        if (from != to) changes.put(pos.immutable(), new Before(from, flags));
    }

    public static InteractionResult useOn(Item item, UseOnContext context, Operation<InteractionResult> original) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel) || capturing != null || !UEvents.heard(UBlockPlaceEvent.class)) return original.call(item, context);
        ItemStack stack = context.getItemInHand();
        ItemStack before = stack.copy();
        InteractionResult result;
        Map<BlockPos, Before> noted;
        capturing = level;
        try {
            result = original.call(item, context);
        } finally {
            capturing = null;
            noted = new LinkedHashMap<>(changes);
            changes.clear();
        }
        if (!result.consumesAction() || noted.isEmpty()) return result;
        List<UPlacedBlock> blocks = new ArrayList<>();
        noted.forEach((pos, old) -> blocks.add(new UPlacedBlock((UPos) (Object) pos, (UBlockState) (Object) old.state,
                (UBlockState) (Object) level.getBlockState(pos), old.flags)));
        BlockPos first = noted.keySet().iterator().next();
        Player player = context.getPlayer();
        if (!post(level, blocks, level.getBlockState(first.relative(context.getClickedFace().getOpposite())), player)) return result;
        List<Map.Entry<BlockPos, Before>> entries = new ArrayList<>(noted.entrySet());
        for (int i = entries.size() - 1; i >= 0; i--) {
            level.setBlock(entries.get(i).getKey(), entries.get(i).getValue().state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        stack.setCount(before.getCount());
        stack.applyComponents(before.getComponents());
        if (player instanceof ServerPlayer server) server.containerMenu.sendAllDataToRemote();
        return InteractionResult.FAIL;
    }

    /** Posts the event; true if it was cancelled. */
    public static boolean post(Level level, List<UPlacedBlock> blocks, BlockState against, Entity entity) {
        return UEvents.post(new UBlockPlaceEvent((ULevel) (Object) level, blocks, (UBlockState) (Object) against, (UEntity) (Object) entity)).cancelled();
    }
}