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
 * 26.4's copy of the shim that a Forge 1.20.1 mod's direct subclass of ForgeFlowingFluid extends (fluids3.rules), for
 * mods that rewrite how their fluid spreads (Mantle's InvertedFluid). Mods run under Mojang's names here, so 1.20.1's
 * FlowingFluid methods are declared under those, with their 1.20.1 signatures, next to 26.4's of the same names. See
 * the 1.21.10 copy for the design. On 26.4 the fluid a block may hold, and the fluid that may replace another, are
 * asked with a fluid state: the fluid's default state, as for every other such call (Fluids26.stateOf).
 */
public abstract class Fluids3Forge extends ForgeFlowingFluid {
    protected Fluids3Forge(Properties properties) {
        super(properties);
    }

    // ---- the 26.4 game calls the mod's 1.20.1 overrides

    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {
        spread((Level) level, pos, fluidState);
    }

    @Override
    protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState state) {
        return getNewLiquid((Level) level, pos, state);
    }

    @Override
    protected Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState state) {
        return getSpread((Level) level, pos, state);
    }

    /** See the 1.21.10 copy: only a mod that overrides the 1.20.1 search gets it called. */
    @Override
    protected int getSlopeDistance(LevelReader level, BlockPos pos, int distance, Direction from, BlockState state, SpreadContext context) {
        if (!OLD_SLOPE.get(getClass())) return super.getSlopeDistance(level, pos, distance, from, state, context);
        return getSlopeDistance(level, pos, distance, from, state, ((Fluids3SpreadAccess) (Object) context).universalcraft$origin(),
                new Short2ObjectOpenHashMap<>(), new Short2BooleanOpenHashMap());
    }

    // ---- 1.20.1's overridable methods; their defaults are the game's own

    protected void spread(Level level, BlockPos pos, FluidState state) {
        super.spread((ServerLevel) level, pos, level.getBlockState(pos), state);
    }

    protected FluidState getNewLiquid(Level level, BlockPos pos, BlockState state) {
        return super.getNewLiquid((ServerLevel) level, pos, state);
    }

    protected Map<Direction, FluidState> getSpread(Level level, BlockPos pos, BlockState state) {
        return super.getSpread((ServerLevel) level, pos, state);
    }

    protected int getSlopeDistance(LevelReader level, BlockPos pos, int distance, Direction from, BlockState state, BlockPos sourcePos,
                                   Short2ObjectMap<Pair<BlockState, FluidState>> states, Short2BooleanMap holes) {
        return super.getSlopeDistance(level, pos, distance, from, state, newContext(level, sourcePos));
    }

    // ---- 1.20.1's helpers

    protected void spreadToSides(Level level, BlockPos pos, FluidState fluidState, BlockState blockState) {
        int amount = fluidState.getAmount() - getDropOff(level);
        if (fluidState.getValue(FALLING)) amount = 7;
        if (amount <= 0) return;
        for (Map.Entry<Direction, FluidState> e : getSpread(level, pos, blockState).entrySet()) {
            Direction direction = e.getKey();
            FluidState next = e.getValue();
            BlockPos to = pos.relative(direction);
            BlockState there = level.getBlockState(to);
            if (canSpreadTo(level, pos, blockState, direction, to, there, level.getFluidState(to), next.getType())) {
                spreadTo(level, to, there, direction, next);
            }
        }
    }

    protected boolean canSpreadTo(BlockGetter level, BlockPos fromPos, BlockState fromState, Direction direction, BlockPos toPos,
                                  BlockState toState, FluidState toFluid, Fluid fluid) {
        return toFluid.canBeReplacedWith(level, toPos, Fluids26.stateOf(fluid), direction)
                && canPassThroughWall(direction, level, fromPos, fromState, toPos, toState)
                && canHoldFluid(level, toPos, toState, fluid);
    }

    /** 1.20.1's canPassThrough: not a source of this fluid, and the wall and the block let it in. */
    protected boolean canPassThrough(BlockGetter level, Fluid fluid, BlockPos pos, BlockState state, Direction direction, BlockPos toPos,
                                     BlockState toState, FluidState toFluid) {
        return !(ForgeFlowingFluid.same(toFluid.getType(), this) && toFluid.isSource())
                && canPassThroughWall(direction, level, pos, state, toPos, toState)
                && canHoldFluid(level, toPos, toState, fluid);
    }

    protected boolean canPassThroughWall(Direction direction, BlockGetter level, BlockPos pos, BlockState state, BlockPos toPos, BlockState toState) {
        return FluidsFlowingAccess.universalcraft$canPassThroughWall(direction, level, pos, state, toPos, toState);
    }

    protected boolean canHoldFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return Fluids3FlowingAccess.universalcraft$canHoldFluid(level, pos, state, Fluids26.stateOf(fluid));
    }

    protected static short getCacheKey(BlockPos a, BlockPos b) {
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
