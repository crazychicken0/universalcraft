package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.Block;
import dev.universalcraft.legacy.EnumParticleTypes;
import dev.universalcraft.legacy.TileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class LWorld {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static java.util.List func_72872_a(net.minecraft.world.level.Level world, Class type, net.minecraft.world.phys.AABB box) {
        if (!net.minecraft.world.entity.Entity.class.isAssignableFrom(type)) {
            dev.universalcraft.legacy.Legacy.unsupported("looking for a mod's own entities");
            return new java.util.ArrayList<>();
        }
        return world.getEntitiesOfClass(type, box);
    }
    public static BlockState func_180495_p(Level world, BlockPos pos) {
        return world.getBlockState(pos);
    }

    public static TileEntity func_175625_s(Level world, BlockPos pos) {
        return LAccess.func_175625_s(world, pos);
    }

    public static boolean func_175623_d(Level world, BlockPos pos) {
        return world.getBlockState(pos).isAir();
    }

    public static boolean func_175656_a(Level world, BlockPos pos, BlockState state) {
        return world.setBlock(pos, state, 3);
    }

    public static boolean func_180501_a(Level world, BlockPos pos, BlockState state, int flags) {
        return world.setBlock(pos, state, flags);
    }

    public static boolean func_175698_g(Level world, BlockPos pos) {
        return world.removeBlock(pos, false);
    }

    public static boolean func_175655_b(Level world, BlockPos pos, boolean drop) {
        return world.destroyBlock(pos, drop);
    }

    public static boolean field_72995_K(Level world) {
        return world.isClientSide();
    }

    public static dev.universalcraft.legacy.WorldProvider field_73011_w(Level world) {
        return dev.universalcraft.legacy.WorldProvider.of(world);
    }

    public static java.util.Random field_73012_v(Level world) {
        return new java.util.Random(world.getRandom().nextLong());
    }

    public static void func_184133_a(Level world, Player except, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
        world.playSound(except, pos, sound, source, volume, pitch);
    }

    public static void func_184148_a(Level world, Player except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
        world.playSound(except, x, y, z, sound, source, volume, pitch);
    }

    /** Client only in 1.12.2 as well. */
    public static void func_184134_a(Level world, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean delay) {
        world.playLocalSound(x, y, z, sound, source, volume, pitch, delay);
    }

    public static boolean func_72838_d(Level world, Entity entity) {
        return world.addFreshEntity(entity);
    }

    public static void func_175666_e(Level world, BlockPos pos, Block block) {
        world.updateNeighbourForOutputSignal(pos, block.peer);
    }

    public static void func_175685_c(Level world, BlockPos pos, Block block, boolean observers) {
        world.updateNeighborsAt(pos, block.peer);
    }

    public static boolean func_175640_z(Level world, BlockPos pos) {
        return world.hasNeighborSignal(pos);
    }

    public static boolean func_175697_a(Level world, BlockPos pos, int radius) {
        return world.isLoaded(pos);
    }

    public static void func_184138_a(Level world, BlockPos pos, BlockState before, BlockState after, int flags) {
        world.sendBlockUpdated(pos, before, after, flags);
    }

    public static void func_175684_a(Level world, BlockPos pos, Block block, int delay) {
        world.scheduleTick(pos, block.peer, delay);
    }

    /** Both only redraw, and particles made on a server go nowhere, as in 1.12.2. */
    public static void func_175704_b(Level world, BlockPos from, BlockPos to) {
    }

    public static void func_175688_a(Level world, EnumParticleTypes type, double x, double y, double z, double dx, double dy, double dz, int[] extra) {
    }

    public static MinecraftServer func_73046_m(Level world) {
        return world.getServer();
    }

    public static boolean isSideSolid(Level world, BlockPos pos, Direction side) {
        return world.getBlockState(pos).isFaceSturdy(world, pos, side);
    }

    public static boolean isSideSolid(Level world, BlockPos pos, Direction side, boolean otherwise) {
        return world.isLoaded(pos) ? isSideSolid(world, pos, side) : otherwise;
    }
}
