package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Fluid types for the game's own fluids and for fluids of mods that do not know Forge, and the link from Fluid to type. */
public final class ForgeFluids {
    /** What UniversalCraft's mixin adds to every {@link Fluid}; mods' fluids override it. */
    public interface Access {
        FluidType getFluidType();
    }

    public static final FluidType EMPTY_TYPE = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.air")
            .density(0).temperature(0).viscosity(0));
    public static final FluidType WATER_TYPE = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.water")
            .canConvertToSource(true).fallDistanceModifier(0F).canExtinguish(true).supportsBoating(true).canHydrate(true)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY).sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)) {
        @Override
        public boolean isVaporizedOnPlacement(Level level, BlockPos pos, FluidStack stack) {
            return ForgeGame.waterEvaporates(level, pos);
        }
    };
    public static final FluidType LAVA_TYPE = new FluidType(FluidType.Properties.create().descriptionId("block.minecraft.lava")
            .lightLevel(15).density(3000).viscosity(6000).temperature(1300).motionScale(0.0023333333333333335D).canSwim(false).canDrown(false)
            .pathType(net.minecraft.world.level.pathfinder.PathType.LAVA).adjacentPathType(null)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA));

    /** Types for fluids of other Fabric mods, described as far as the game itself tells. */
    private static final Map<Fluid, FluidType> OTHERS = new ConcurrentHashMap<>();

    private ForgeFluids() { }

    public static FluidType type(Fluid fluid) {
        return ((Access) fluid).getFluidType();
    }

    /** What Forge's Fluid.getFluidType returns for fluids that do not override it. */
    public static FluidType defaultType(Fluid fluid) {
        if (fluid == Fluids.EMPTY) return EMPTY_TYPE;
        if (ForgeGame.isWater(fluid)) return WATER_TYPE;
        if (ForgeGame.isLava(fluid)) return LAVA_TYPE;
        // Forge requires mods to give every fluid a type; a Fabric mod's fluid gets one named like its block.
        return OTHERS.computeIfAbsent(fluid, f -> {
            String name = f.defaultFluidState().createLegacyBlock().getBlock().getDescriptionId();
            int light = f.defaultFluidState().createLegacyBlock().getLightEmission();
            FluidType type = new FluidType(FluidType.Properties.create().descriptionId(name).lightLevel(light));
            FABRIC_TYPES.add(type);
            return type;
        });
    }

    /** Types made here for other Fabric mods' fluids (by defaultType). */
    private static final java.util.Set<FluidType> FABRIC_TYPES = ConcurrentHashMap.newKeySet();

    /**
     * Whether a type was made by a converted Forge mod: not the game's own and not one made here for another Fabric
     * mod's fluid. Only these get Forge's entity and pathfinding behaviour (fluids2 mixins); the rest keep the game's.
     */
    public static boolean isModType(FluidType type) {
        return !isVanilla(type) && !FABRIC_TYPES.contains(type);
    }

    public static boolean isVanilla(FluidType type) {
        return type == EMPTY_TYPE || type == WATER_TYPE || type == LAVA_TYPE;
    }

    public static String defaultDescriptionId(FluidType type) {
        ResourceLocation id = ForgeFluidTypes.key(type);
        return id == null ? "fluid_type.unregistered" : "fluid_type." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public static Optional<FluidStack> contained(ItemStack stack) {
        return FluidUtil.getFluidContained(stack);
    }

    static ResourceLocation fluidId(Fluid fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid);
    }
}
