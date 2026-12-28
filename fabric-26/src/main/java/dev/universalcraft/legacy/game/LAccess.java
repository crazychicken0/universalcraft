package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.PeerBlockEntity;
import dev.universalcraft.legacy.TileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class LAccess {
    public static BlockState func_180495_p(BlockGetter world, BlockPos pos) {
        return world.getBlockState(pos);
    }

    public static TileEntity func_175625_s(BlockGetter world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof PeerBlockEntity peer ? peer.tile : null;
    }

    public static boolean func_175623_d(BlockGetter world, BlockPos pos) {
        return world.getBlockState(pos).isAir();
    }
}
