package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * NeoForge's additions to BlockState (neo1211-26.rules). Each asked the block, which a mod's block could override: a
 * block's own method of that name is still asked, and NeoForge's default answers for the rest.
 */
public final class NeoBlockStates {
    private NeoBlockStates() { }

    private record Key(Class<?> block, String name, int arguments) { }

    private static final Map<Key, List<Method>> OWN = new ConcurrentHashMap<>();

    /** The block's own method of that name taking these arguments, called; the fallback if it has none. */
    @SuppressWarnings("unchecked")
    private static <T> T ask(BlockState state, String name, T fallback, Object... arguments) {
        Block block = state.getBlock();
        List<Method> found = OWN.computeIfAbsent(new Key(block.getClass(), name, arguments.length), key ->
                Arrays.stream(key.block().getMethods())
                        .filter(m -> m.getName().equals(key.name()) && m.getParameterCount() == key.arguments())
                        .toList());
        for (Method method : found) {
            Class<?>[] types = method.getParameterTypes();
            boolean fits = true;
            for (int i = 0; i < types.length && fits; i++) {
                fits = arguments[i] == null ? !types[i].isPrimitive() : types[i].isPrimitive() || types[i].isInstance(arguments[i]);
            }
            if (!fits) continue;
            try {
                method.setAccessible(true);
                Object answer = method.invoke(block, arguments);
                return method.getReturnType() == void.class ? fallback : (T) answer;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("could not ask " + block + " for " + name, e);
            }
        }
        return fallback;
    }

    private static boolean has(BlockState state, String name, Object... arguments) {
        Object missing = new Object();
        return ask(state, name, missing, arguments) != missing;
    }

    public static boolean supportsExternalFaceHiding(BlockState state) {
        return ask(state, "supportsExternalFaceHiding", true, state);
    }

    public static boolean hidesNeighborFace(BlockState state, BlockGetter level, BlockPos pos, BlockState neighbor, Direction side) {
        return ask(state, "hidesNeighborFace", false, level, pos, state, neighbor, side);
    }

    public static BlockState getAppearance(BlockState state, BlockAndLightGetter level, BlockPos pos, Direction side,
            BlockState queryState, BlockPos queryPos) {
        return ask(state, "getAppearance", state, state, level, pos, side, queryState, queryPos);
    }

    public static boolean emissiveRendering(BlockState state, BlockGetter level, BlockPos pos) {
        return ask(state, "emissiveRendering", false, state, level, pos);
    }

    public static boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return ask(state, "isLadder", state.is(BlockTags.CLIMBABLE), state, level, pos, entity);
    }

    public static boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return ask(state, "isFlammable", false, state, level, pos, side);
    }

    public static int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return ask(state, "getFlammability", 0, state, level, pos, side);
    }

    public static int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return ask(state, "getFireSpreadSpeed", 0, state, level, pos, side);
    }

    public static boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
        return ask(state, "isFireSource", false, state, level, pos, side);
    }

    public static Integer getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon) {
        return ask(state, "getBeaconColorMultiplier", null, state, level, pos, beacon);
    }

    public static boolean isConduitFrame(BlockState state, LevelReader level, BlockPos pos, BlockPos conduit) {
        return ask(state, "isConduitFrame", false, state, level, pos, conduit);
    }

    public static ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ask(state, "getCloneItemStack", new ItemStack(state.getBlock()), state, target, level, pos, player);
    }

    public static Stream<TagKey<Block>> getTags(BlockState state) {
        return state.getBlock().builtInRegistryHolder().tags();
    }

    public static boolean getWeakChanges(BlockState state, LevelReader level, BlockPos pos) {
        return ask(state, "getWeakChanges", false, state, level, pos);
    }

    public static void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        ask(state, "onNeighborChange", null, state, level, pos, neighbor);
    }

    public static boolean shouldDisplayFluidOverlay(BlockState state, BlockAndLightGetter level, BlockPos pos, FluidState fluid) {
        return ask(state, "shouldDisplayFluidOverlay", false, state, level, pos, fluid);
    }

    public static boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        return ask(state, "addRunningEffects", false, state, level, pos, entity);
    }

    public static boolean addLandingEffects(BlockState state, ServerLevel level, BlockPos pos, BlockState other,
            LivingEntity entity, int particles) {
        return ask(state, "addLandingEffects", false, state, level, pos, other, entity, particles);
    }

    public static boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return ask(state, "canEntityDestroy", true, state, level, pos, entity);
    }

    public static boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return ask(state, "canDropFromExplosion", true, state, level, pos, explosion);
    }

    public static void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (!has(state, "onBlockExploded", state, level, pos, explosion)) level.removeBlock(pos, false);
    }

    public static void onCaughtFire(BlockState state, Level level, BlockPos pos, Direction side, LivingEntity igniter) {
        ask(state, "onCaughtFire", null, state, level, pos, side, igniter);
    }

    public static void onDestroyedByPushReaction(BlockState state, Level level, BlockPos pos, Direction push, FluidState fluid) {
        if (!has(state, "onDestroyedByPushReaction", state, level, pos, push, fluid)) level.removeBlock(pos, false);
    }
}
