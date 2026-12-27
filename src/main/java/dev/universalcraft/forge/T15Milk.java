package dev.universalcraft.forge;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;

/**
 * tinkers15: Forge's milk fluid (ForgeMod.enableMilkFluid, MILK_TYPE, MILK, FLOWING_MILK), which Tinkers' Construct
 * turns on. As in Forge 1.20.1 it is registered only once a mod asked for it, before any mod's entries of the same
 * registry: the fluid type minecraft:milk (density and viscosity 1024, the bucket's fill and empty sounds) and the
 * fluids minecraft:milk and minecraft:flowing_milk, whose bucket is the milk bucket. A milk bucket then holds a bucket
 * of milk for Forge's fluid handlers (FluidBucketWrapper). Forge's client textures for it (forge:block/milk_still,
 * milk_flowing) are not part of the game, so a client draws it without them.
 */
public final class T15Milk {
    public static final ResourceLocation MILK = ResourceLocation.withDefaultNamespace("milk");
    public static final ResourceLocation FLOWING_MILK = ResourceLocation.withDefaultNamespace("flowing_milk");

    private static boolean enabled;

    private T15Milk() { }

    /** ForgeMod.enableMilkFluid */
    public static void enable() {
        enabled = true;
    }

    /** The milk fluid, if it was registered. */
    public static Fluid fluid() {
        return enabled && BuiltInRegistries.FLUID.containsKey(MILK) ? BuiltInRegistries.FLUID.getValue(MILK) : null;
    }

    /** Forge's own fluid type entry, before the mods' (ForgeBootstrap). */
    static void registerType() {
        Registry<FluidType> types = ForgeFluidTypes.registry();
        if (!enabled || types.containsKey(MILK)) return;
        ForgeRegistration.register(types, MILK, () -> new FluidType(FluidType.Properties.create()
                .density(1024).viscosity(1024)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)), false);
    }

    /** Forge's own fluid entries, before the mods' (ForgeBootstrap). */
    static void registerFluids() {
        if (!enabled || BuiltInRegistries.FLUID.containsKey(MILK)) return;
        Registry<FluidType> types = ForgeFluidTypes.registry();
        ForgeFlowingFluid.Properties properties = new ForgeFlowingFluid.Properties(() -> types.getValue(MILK),
                () -> BuiltInRegistries.FLUID.getValue(MILK), () -> BuiltInRegistries.FLUID.getValue(FLOWING_MILK))
                .bucket(() -> Items.MILK_BUCKET);
        ForgeRegistration.register(BuiltInRegistries.FLUID, MILK, () -> new ForgeFlowingFluid.Source(properties), false);
        ForgeRegistration.register(BuiltInRegistries.FLUID, FLOWING_MILK, () -> new ForgeFlowingFluid.Flowing(properties), false);
    }
}
