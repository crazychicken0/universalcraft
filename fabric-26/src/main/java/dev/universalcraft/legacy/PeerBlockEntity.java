package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The game's block entity of one 1.12.2 tile entity. One type serves all: the block makes the right tile entity. */
public class PeerBlockEntity extends BlockEntity {
    static BlockEntityType<PeerBlockEntity> type;
    private static final String KEY = "universalcraft_tile";

    public final TileEntity tile;
    boolean broken;

    private PeerBlockEntity(TileEntity tile, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.tile = tile;
        tile.host = this;
        tile.field_174879_c = pos.immutable();
        tile.field_145854_h = Block.of(state.getBlock());
    }

    static PeerBlockEntity of(TileEntity tile, BlockPos pos, BlockState state) {
        return tile instanceof IInventory ? new Holding(tile, pos, state) : new PeerBlockEntity(tile, pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        tile.field_145850_b = level;
        tile.func_145829_t();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(KEY, CompoundTag.CODEC).ifPresent(tile::func_145839_a);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(KEY, CompoundTag.CODEC, tile.func_189515_b(new CompoundTag()));
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag out = new CompoundTag();
        out.put(KEY, tile.func_189517_E_());
        return out;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        return tile.func_145842_c(id, param);
    }

    /** A tile entity that is an inventory is a container to the game, so hoppers and drops work as with its own. */
    private static final class Holding extends PeerBlockEntity implements Container {
        private Holding(TileEntity tile, BlockPos pos, BlockState state) {
            super(tile, pos, state);
        }

        private IInventory inventory() {
            return (IInventory) tile;
        }

        @Override
        public int getContainerSize() {
            return inventory().func_70302_i_();
        }

        @Override
        public boolean isEmpty() {
            return inventory().func_191420_l();
        }

        @Override
        public ItemStack getItem(int slot) {
            return inventory().func_70301_a(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            return inventory().func_70298_a(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return inventory().func_70304_b(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            inventory().func_70299_a(slot, stack);
        }

        @Override
        public int getMaxStackSize() {
            return inventory().func_70297_j_();
        }

        @Override
        public boolean stillValid(Player player) {
            return inventory().func_70300_a(player);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return inventory().func_94041_b(slot, stack);
        }

        @Override
        public void clearContent() {
            inventory().func_174888_l();
        }
    }
}
