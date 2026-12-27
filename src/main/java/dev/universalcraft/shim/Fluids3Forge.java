package dev.universalcraft.shim;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.fluids26.FluidsFlowingAccess;
import dev.universalcraft.forge.fluids3.Fluids3FlowingAccess;
import dev.universalcraft.forge.fluids3.Fluids3SpreadAccess;
import it.unimi.dsi.fastutil.shorts.Short2BooleanMap;
import it.unimi.dsi.fastutil.shorts.Short2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.ForgeFlowingFluid;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;

/**
 * What a Forge 1.20.1 mod's direct subclass of ForgeFlowingFluid extends instead (fluids3.rules), for mods that rewrite
 * how their fluid spreads (Mantle's InvertedFluid, which flows up). 1.20.1's FlowingFluid let such mods override
 * spread, getNewLiquid, getSpread and getSlopeDistance with the signatures of that time, and call its helpers
 * (spreadToSides, canSpreadTo, canPassThroughWall, canHoldFluid, getCacheKey; most of them private, opened by Forge's
 * access transformers). 1.21.10 changed those signatures (a ServerLevel, the block state passed in, a SpreadContext
 * instead of two caches) and dropped or made static some helpers.
 *
 * <p>This class declares the 1.20.1 methods under their intermediary names, so the mod's overrides override them and
 * its calls reach them, and overrides the 1.21.10 methods to call them: the game calls the mod's spreading code. The
 * 1.20.1 defaults go back to the game's own 1.21.10 methods (non-virtually), so a mod that overrides only some of them,
 * or calls super, gets the game's behaviour for the rest. The helpers are 1.20.1's, built on the game's own wall and
 * fluid-holding tests.
 */
public abstract class Fluids3Forge extends ForgeFlowingFluid {
    protected Fluids3Forge(Properties properties) {
        super(properties);
    }

    // ---- the 1.21.10 game calls the mod's 1.20.1 overrides

    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {
        method_15725(level, pos, fluidState);
    }

    @Override
    protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState state) {
        return method_15727(level, pos, state);
    }

    @Override
    protected Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState state) {
        return method_15726(level, pos, state);
    }

    /**
     * The game's search for the nearest drop, called by the game's getSpread. A mod that overrides the 1.20.1 search
     * gets it called, with the spread's origin and fresh caches (1.20.1's getSpread made fresh ones for each spread too);
     * others keep the game's search and its shared cache.
     */
    @Override
    protected int getSlopeDistance(LevelReader level, BlockPos pos, int distance, Direction from, BlockState state, SpreadContext context) {
        if (!OLD_SLOPE.get(getClass())) return super.getSlopeDistance(level, pos, distance, from, state, context);
        return method_15742(level, pos, distance, from, state, ((Fluids3SpreadAccess) (Object) context).universalcraft$origin(),
                new Short2ObjectOpenHashMap<>(), new Short2BooleanOpenHashMap());
    }

    // ---- 1.20.1's overridable methods; their defaults are the game's own

    /** 1.20.1's spread(level, pos, state): the game's spread, given the block there. */
    protected void method_15725(Level level, BlockPos pos, FluidState state) {
        super.spread((ServerLevel) level, pos, level.getBlockState(pos), state);
    }

    /** 1.20.1's getNewLiquid(level, pos, state). */
    protected FluidState method_15727(Level level, BlockPos pos, BlockState state) {
        return super.getNewLiquid((ServerLevel) level, pos, state);
    }

    /** 1.20.1's getSpread(level, pos, state). */
    protected Map<Direction, FluidState> method_15726(Level level, BlockPos pos, BlockState state) {
        return super.getSpread((ServerLevel) level, pos, state);
    }

    /**
     * 1.20.1's getSlopeDistance with its two caches, keyed by {@link #method_15747} from sourcePos. The game's search
     * takes one context per spread that caches the same things; a fresh one from sourcePos gives the same answer.
     */
    protected int method_15742(LevelReader level, BlockPos pos, int distance, Direction from, BlockState state, BlockPos sourcePos,
                               Short2ObjectMap<Pair<BlockState, FluidState>> states, Short2BooleanMap holes) {
        return super.getSlopeDistance(level, pos, distance, from, state, newContext(level, sourcePos));
    }

    // ---- 1.20.1's helpers

    /**
     * 1.20.1's spreadToSides: the amount left after the drop-off (7 when falling), spread to each side getSpread picks
     * that canSpreadTo allows.
     */
    protected void method_15744(Level level, BlockPos pos, FluidState fluidState, BlockState blockState) {
        int amount = fluidState.getAmount() - getDropOff(level);
        if (fluidState.getValue(FALLING)) amount = 7;
        if (amount <= 0) return;
        for (Map.Entry<Direction, FluidState> e : method_15726(level, pos, blockState).entrySet()) {
            Direction direction = e.getKey();
            FluidState next = e.getValue();
            BlockPos to = pos.relative(direction);
            BlockState there = level.getBlockState(to);
            if (method_15738(level, pos, blockState, direction, to, there, level.getFluidState(to), next.getType())) {
                spreadTo(level, to, there, direction, next);
            }
        }
    }

    /** 1.20.1's canSpreadTo: the fluid there gives way, the wall between lets it through and the block can hold it. */
    protected boolean method_15738(BlockGetter level, BlockPos fromPos, BlockState fromState, Direction direction, BlockPos toPos,
                                   BlockState toState, FluidState toFluid, Fluid fluid) {
        return toFluid.canBeReplacedWith(level, toPos, fluid, direction)
                && method_15732(direction, level, fromPos, fromState, toPos, toState)
                && method_15754(level, toPos, toState, fluid);
    }

    /** 1.20.1's canPassThroughWall (an instance method then): the game's own test, static since. */
    protected boolean method_15732(Direction direction, BlockGetter level, BlockPos pos, BlockState state, BlockPos toPos, BlockState toState) {
        return FluidsFlowingAccess.universalcraft$canPassThroughWall(direction, level, pos, state, toPos, toState);
    }

    /** 1.20.1's canHoldFluid (an instance method then): the game's own test, static since. */
    protected boolean method_15754(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return Fluids3FlowingAccess.universalcraft$canHoldFluid(level, pos, state, fluid);
    }

    /** 1.20.1's getCacheKey: the horizontal offset between two positions, a byte each. */
    protected static short method_15747(BlockPos a, BlockPos b) {
        int x = a.getX() - b.getX();
        int z = a.getZ() - b.getZ();
        return (short) ((x + 128 & 255) << 8 | z + 128 & 255);
    }

    // ---- the game's search context, a protected inner class with a package-private or private constructor

    private static final MethodHandle NEW_CONTEXT;

    static {
        try {
            Constructor<SpreadContext> c = SpreadContext.class.getDeclaredConstructor(FlowingFluid.class, BlockGetter.class, BlockPos.class);
            c.setAccessible(true);
            NEW_CONTEXT = MethodHandles.lookup().unreflectConstructor(c);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** A fresh search context of this fluid from origin, as the game's getSpread makes one per spread. */
    private SpreadContext newContext(BlockGetter level, BlockPos origin) {
        try {
            return (SpreadContext) NEW_CONTEXT.invoke((FlowingFluid) this, level, origin);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    // ---- which classes override the 1.20.1 search

    private static final Class<?>[] SLOPE_PARAMS = {LevelReader.class, BlockPos.class, int.class, Direction.class, BlockState.class,
            BlockPos.class, Short2ObjectMap.class, Short2BooleanMap.class};

    private static final ClassValue<Boolean> OLD_SLOPE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Fluids3Forge.class; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (!Modifier.isStatic(m.getModifiers()) && Arrays.equals(m.getParameterTypes(), SLOPE_PARAMS)) return true;
                }
            }
            return false;
        }
    };
}
