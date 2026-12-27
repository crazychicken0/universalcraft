package dev.universalcraft.backend;

import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UHost;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** This game version's side of the universal layer: the services frontends ask for. Its mixins post the events. */
public final class Backend implements ModInitializer, UHost {
    @Override
    public void onInitialize() {
        UEvents.host(this);
    }

    @Override
    public boolean mobGriefingRule(ULevel level) {
        return (Object) level instanceof ServerLevel server && MobRule.mobGriefing(server);
    }

    @Override
    public UBlockBreakEvent breakBlock(ULevel uLevel, UPos uPos, UPlayer uPlayer, boolean refused) {
        Level level = (Level) (Object) uLevel;
        BlockPos pos = (BlockPos) (Object) uPos;
        ServerPlayer player = (ServerPlayer) (Object) uPlayer;
        BlockState state = level.getBlockState(pos);
        UBlockBreakEvent event = new UBlockBreakEvent(uLevel, (UPos) (Object) pos.immutable(), (UBlockState) (Object) state, uPlayer);
        event.setCancelled(refused || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer()));
        if (!UEvents.heard(UBlockBreakEvent.class)) return event;
        // Tell the client the block is gone at once, then hear the listeners.
        if (level.getBlockEntity(pos) == null) player.connection.send(new ClientboundBlockUpdatePacket(pos, level.getFluidState(pos).createLegacyBlock()));
        UEvents.post(event);
        if (event.cancelled()) {
            player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                var packet = be.getUpdatePacket();
                if (packet != null) player.connection.send(packet);
            }
        }
        return event;
    }

    @Override
    public UPos posOf(int x, int y, int z) {
        return (UPos) (Object) new BlockPos(x, y, z);
    }

    @Override
    public int posX(UPos pos) {
        return pos(pos).getX();
    }

    @Override
    public int posY(UPos pos) {
        return pos(pos).getY();
    }

    @Override
    public int posZ(UPos pos) {
        return pos(pos).getZ();
    }

    @Override
    public UPos posPlus(UPos pos, int dx, int dy, int dz) {
        BlockPos p = pos(pos);
        return (UPos) (Object) new BlockPos(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
    }

    @Override
    public String blockId(UBlockState state) {
        return BuiltInRegistries.BLOCK.getKey(((BlockState) (Object) state).getBlock()).toString();
    }

    @Override
    public boolean isClient(ULevel level) {
        return world(level).isClientSide();
    }

    @Override
    public UBlockState block(ULevel level, UPos pos) {
        return (UBlockState) (Object) world(level).getBlockState(pos(pos));
    }

    @Override
    public boolean setBlock(ULevel level, UPos pos, String blockId) {
        ResourceLocation id = ResourceLocation.parse(blockId);
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IllegalArgumentException("there is no block " + id));
        return set(level, pos, block.defaultBlockState());
    }

    @Override
    public boolean setBlock(ULevel level, UPos pos, UBlockState state) {
        return set(level, pos, (BlockState) (Object) state);
    }

    private static boolean set(ULevel level, UPos pos, BlockState state) {
        LevelAccessor world = world(level);
        return !world.isClientSide() && world.setBlock(pos(pos), state, Block.UPDATE_ALL);
    }

    @Override
    public boolean dropItem(ULevel level, UPos pos, String itemId, int count) {
        ResourceLocation id = ResourceLocation.parse(itemId);
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new IllegalArgumentException("there is no item " + id));
        if (count < 1) throw new IllegalArgumentException("count must be 1 or more, not " + count);
        if (!((Object) level instanceof ServerLevelAccessor server)) return false;
        BlockPos at = pos(pos);
        boolean all = true;
        int most = new ItemStack(item).getMaxStackSize();
        for (int left = count; left > 0; left -= most) {
            ItemEntity entity = new ItemEntity(server.getLevel(), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5,
                    new ItemStack(item, Math.min(left, most)));
            entity.setDefaultPickUpDelay();
            all &= world(level).addFreshEntity(entity);
        }
        return all;
    }

    @Override
    public String playerName(UPlayer player) {
        return ((Player) (Object) (UEntity) player).getName().getString();
    }

    @Override
    public void sendMessage(UPlayer player, String text) {
        NativeVersion.message((Player) (Object) player, text);
    }

    private static BlockPos pos(UPos pos) {
        return (BlockPos) (Object) pos;
    }

    /** A level, or the region the world generator hands out. */
    private static LevelAccessor world(ULevel level) {
        return (LevelAccessor) (Object) level;
    }
}
