package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

public class SPacketUpdateTileEntity {
    private final CompoundTag tag;

    public SPacketUpdateTileEntity(BlockPos pos, int type, CompoundTag tag) {
        this.tag = tag;
    }

    public CompoundTag func_148857_g() {
        return tag;
    }
}
