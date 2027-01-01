package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidType;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Produces the user's carried NeoForge FluidType without linking that optional API during startup. */
public final class NeoFluidTypes {
    private static final String NEO_TYPE = "net.neoforged.neoforge.fluids.FluidType";
    private static final Map<Fluid, Object> TYPES = new ConcurrentHashMap<>();
    private static final Map<FluidType, Object> ADAPTED = new ConcurrentHashMap<>();

    private NeoFluidTypes() { }

    public static Object ofState(FluidState state) {
        return of(state.getType());
    }

    public static Object of(Fluid fluid) {
        return TYPES.computeIfAbsent(fluid, NeoFluidTypes::resolve);
    }

    private static Object resolve(Fluid fluid) {
        try {
            Class<?> neo = Class.forName(NEO_TYPE, false, NeoFluidTypes.class.getClassLoader());
            // Forge also adds getFluidType, with a different return type. Look up the exact NeoForge descriptor.
            var lookup = MethodHandles.privateLookupIn(fluid.getClass(), MethodHandles.lookup());
            try {
                var getter = lookup.findVirtual(fluid.getClass(), "getFluidType", MethodType.methodType(neo));
                return getter.invoke(fluid);
            } catch (NoSuchMethodException absent) {
                FluidType type = fluid instanceof ForgeFluids.Access access ? access.getFluidType() : ForgeFluids.defaultType(fluid);
                return ADAPTED.computeIfAbsent(type, source -> adapt(neo, source));
            }
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot resolve the NeoForge type of " + fluid, e);
        }
    }

    static Object adapt(Class<?> neo, FluidType type) {
        try {
            Class<?> builder = Class.forName(neo.getName() + "$Properties", true, neo.getClassLoader());
            Object properties = builder.getMethod("create").invoke(null);
            builder.getMethod("descriptionId", String.class).invoke(properties, type.getDescriptionId());
            builder.getMethod("lightLevel", int.class).invoke(properties, type.getLightLevel());
            builder.getMethod("density", int.class).invoke(properties, type.getDensity());
            builder.getMethod("temperature", int.class).invoke(properties, type.getTemperature());
            builder.getMethod("viscosity", int.class).invoke(properties, type.getViscosity());
            builder.getMethod("rarity", Rarity.class).invoke(properties, type.getRarity());
            return neo.getConstructor(builder).newInstance(properties);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot adapt fluid type " + type.getDescriptionId(), e);
        }
    }
}
