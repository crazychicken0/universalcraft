package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/** A tile entity as 1.12.2 knew it; {@link PeerBlockEntity} is its block entity in the game. */
public class TileEntity {
    PeerBlockEntity host;
    /** Forge's "never culled". */
    public static final net.minecraft.world.phys.AABB INFINITE_EXTENT_AABB = new net.minecraft.world.phys.AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
            Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
    public Block field_145854_h;
    public Level field_145850_b;
    public BlockPos field_174879_c = BlockPos.ZERO;

    public TileEntity() {
    }

    public Level func_145831_w() {
        return field_145850_b;
    }

    public BlockPos func_174877_v() {
        return field_174879_c;
    }

    public void func_145839_a(CompoundTag tag) {
    }

    public CompoundTag func_189515_b(CompoundTag tag) {
        return tag;
    }

    public void func_70296_d() {
        if (host != null && field_145850_b != null) host.setChanged();
    }

    public void func_145829_t() {
    }

    public CompoundTag func_189517_E_() {
        return func_189515_b(new CompoundTag());
    }

    public SPacketUpdateTileEntity func_189518_D_() {
        return null;
    }

    public boolean func_145842_c(int id, int param) {
        return false;
    }

    public Block func_145838_q() {
        return field_145850_b == null ? null : Block.of(field_145850_b.getBlockState(field_174879_c).getBlock());
    }

    public int func_145832_p() {
        return field_145850_b == null ? 0 : func_145838_q().func_176201_c(field_145850_b.getBlockState(field_174879_c));
    }

    public double func_145833_n() {
        return 4096;
    }
}
