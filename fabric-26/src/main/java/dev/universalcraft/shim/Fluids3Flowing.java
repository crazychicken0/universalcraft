package dev.universalcraft.shim;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * A flowing fluid made of two objects, as every flowing fluid was until 26.4: a source and a flowing one, registered
 * apart, each naming the other through getSource()/getFlowing() (which returned fluids then), with FALLING on both
 * objects' states and LEVEL (1 to 8) on the flowing one's. 26.4 made its own flowing fluids one object each, whose
 * getSource()/getFlowing(n) return states. This class keeps the two objects and ties them together where 26.4 asks:
 * getSource() is a state of the source object, getFlowing(n) one of the flowing object (falling when n is 8, which is
 * when the older game asked for a falling one), isFalling reads FALLING. See fluids26's DESIGN.md, which describes the
 * same for Forge's ForgeFlowingFluid, which extends this.
 *
 * <p>What mods' own subclasses of FlowingFluid made for an older game extend instead on 26.4 (fluids3-26.rules), for
 * example Architectury's ArchitecturyFlowingFluid. Their getSource()/getFlowing() overrides, which return fluids, can not
 * be declared here next to 26.4's methods of the same names (Java does not allow it), so they are found by reflection
 * and called from {@link #universalcraft$source()} and {@link #universalcraft$flowing()}.
 */
public abstract class Fluids3Flowing extends FlowingFluid {
    /** FlowingFluid.FALLING up to 1.21.10, which 26.4 dropped; mods reach it through Fluids26.falling. */
    public static final BooleanProperty FALLING = BooleanProperty.create("falling");

    protected Fluids3Flowing() {
        this(Fluid.Properties.of());
    }

    protected Fluids3Flowing(Fluid.Properties properties) {
        super(properties);
    }

    /** FALLING only, as FlowingFluid had; LEVEL is the flowing object's own (mods' flowing classes add it). */
    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
        builder.add(FALLING);
    }

    /** 26.4's FlowingFluid sets SOURCE and LEVEL here, which these states do not have; Fluid's own keeps the state. */
    @Override
    protected FluidState makeDefaultState(FluidState state) {
        return state;
    }

    /** The older getFlowing(amount, falling): a state of the flowing object. */
    public FluidState getFlowing(int amount, boolean falling) {
        return universalcraft$flowing().defaultFluidState().setValue(LEVEL, amount).setValue(FALLING, falling);
    }

    /** The older getSource(falling): a state of the source object. */
    public FluidState getSource(boolean falling) {
        return universalcraft$source().defaultFluidState().setValue(FALLING, falling);
    }

    @Override
    public FluidState getFlowing(int amount) {
        return getFlowing(amount, amount == 8);
    }

    @Override
    public FluidState getSource() {
        return getSource(false);
    }

    @Override
    public boolean isFalling(FluidState state) {
        return state.getValue(FALLING);
    }

    /** Fluid.isSame up to 1.21.10 (and FluidSameMixin's on 26.4): the same object. Mods override it to pair theirs. */
    public boolean isSame(Fluid other) {
        return this == other;
    }

    /** The older game let mobs path through any liquid but lava. */
    @Override
    public boolean isPathfindable() {
        return !builtInRegistryHolder().is(FluidTags.LAVA);
    }

    /**
     * Until 26.4 the game reset or halved fall distance in fluids by their tags (water, lava); 26.4 asks the fluid, and
     * an unset multiplier (0) would cancel every fall. A fluid in those tags answers as the game's own fluid does.
     */
    @Override
    public float getFallDistanceMultiplier() {
        if (builtInRegistryHolder().is(FluidTags.WATER)) return Fluids.WATER.getFallDistanceMultiplier();
        if (builtInRegistryHolder().is(FluidTags.LAVA)) return Fluids.LAVA.getFallDistanceMultiplier();
        return 1.0F;
    }

    // ---- the pair

    /** The source object: the mod's own getSource() returning a fluid, else {@link #universalcraft$pairedSource()}. */
    public final Fluid universalcraft$source() {
        MethodHandle h = OLD.get(getClass())[0];
        return h == null ? universalcraft$pairedSource() : call(h);
    }

    /** The flowing object: the mod's own getFlowing() returning a fluid, else {@link #universalcraft$pairedFlowing()}. */
    public final Fluid universalcraft$flowing() {
        MethodHandle h = OLD.get(getClass())[1];
        return h == null ? universalcraft$pairedFlowing() : call(h);
    }

    /** The source object of a fluid whose class names none itself (ForgeFlowingFluid's properties). */
    protected Fluid universalcraft$pairedSource() {
        throw new IllegalStateException(getClass().getName() + " names no source fluid (getSource)");
    }

    /** The flowing object of a fluid whose class names none itself. */
    protected Fluid universalcraft$pairedFlowing() {
        throw new IllegalStateException(getClass().getName() + " names no flowing fluid (getFlowing)");
    }

    private Fluid call(MethodHandle h) {
        try {
            return (Fluid) h.invokeExact((Fluids3Flowing) this);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /** Per class: the handles of its own getSource() and getFlowing() returning a fluid, or null. */
    private static final ClassValue<MethodHandle[]> OLD = new ClassValue<>() {
        @Override
        protected MethodHandle[] computeValue(Class<?> type) {
            return new MethodHandle[] {find(type, "getSource"), find(type, "getFlowing")};
        }
    };

    private static MethodHandle find(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Fluids3Flowing.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraftforge.fluids.")) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 0 && m.getReturnType() == Fluid.class && !Modifier.isStatic(m.getModifiers())) {
                    try {
                        m.setAccessible(true);
                        return MethodHandles.lookup().unreflect(m).asType(MethodType.methodType(Fluid.class, Fluids3Flowing.class));
                    } catch (IllegalAccessException | RuntimeException e) {
                        throw new IllegalStateException("cannot call " + c.getName() + "." + name + "()", e);
                    }
                }
            }
        }
        return null;
    }
}
