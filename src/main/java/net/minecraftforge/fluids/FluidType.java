package net.minecraftforge.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.SoundAction;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.common.util.Lazy;

import java.util.HashMap;
import java.util.Map;

/**
 * What kind of fluid a {@link net.minecraft.world.level.material.Fluid} is: its name, light, density, temperature,
 * viscosity, rarity and sounds, and how entities move, swim, drown, burn out and path in it. The entity, level, boating
 * and hydration parts are asked by UniversalCraft's fluids2 layer where Forge's patched game asked them, for fluids of
 * converted Forge mods; the game's own fluids and other Fabric mods' fluids keep the game's behaviour.
 */
public class FluidType {
    public static final int BUCKET_VOLUME = 1000;
    public static final Lazy<Integer> SIZE = Lazy.of(() -> net.minecraftforge.registries.ForgeRegistries.FLUID_TYPES.get().getKeys().size());

    protected final Map<SoundAction, SoundEvent> sounds;
    private final String descriptionId;
    private final boolean canConvertToSource;
    private final int lightLevel;
    private final int density;
    private final int temperature;
    private final int viscosity;
    private final Rarity rarity;
    private final double motionScale;
    private final boolean canPushEntity;
    private final boolean canSwim;
    private final boolean canDrown;
    private final float fallDistanceModifier;
    private final boolean canExtinguish;
    private final boolean supportsBoating;
    private final boolean canHydrate;
    private final PathType pathType;
    private final PathType adjacentPathType;

    public FluidType(Properties properties) {
        this.descriptionId = properties.descriptionId;
        this.canConvertToSource = properties.canConvertToSource;
        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.temperature = properties.temperature;
        this.viscosity = properties.viscosity;
        this.rarity = properties.rarity;
        this.sounds = Map.copyOf(properties.sounds);
        this.motionScale = properties.motionScale;
        this.canPushEntity = properties.canPushEntity;
        this.canSwim = properties.canSwim;
        this.canDrown = properties.canDrown;
        this.fallDistanceModifier = properties.fallDistanceModifier;
        this.canExtinguish = properties.canExtinguish;
        this.supportsBoating = properties.supportsBoating;
        this.canHydrate = properties.canHydrate;
        this.pathType = properties.pathType;
        this.adjacentPathType = properties.adjacentPathType;
    }

    /* Entity-based accessors, asked for an entity in a fluid of this type (see ForgeEntityFluids). */

    /** How strongly the fluid's current pushes the entity. */
    public double motionScale(Entity entity) {
        return motionScale;
    }

    public boolean canPushEntity(Entity entity) {
        return canPushEntity;
    }

    public boolean canSwim(Entity entity) {
        return canSwim;
    }

    /** What the fall distance is multiplied by each tick the entity is in the fluid. */
    public float getFallDistanceModifier(Entity entity) {
        return fallDistanceModifier;
    }

    public boolean canExtinguish(Entity entity) {
        return canExtinguish;
    }

    public void setItemMovement(ItemEntity entity) {
        Vec3 velocity = entity.getDeltaMovement();
        entity.setDeltaMovement(velocity.x * 0.99F,
                velocity.y + (velocity.y < 0.06F ? 5.0E-4F : 0.0F), velocity.z * 0.99F);
    }

    /** Moves a living entity whose feet are in the fluid; false lets the game move it as in water. */
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        return false;
    }

    public boolean canDrownIn(LivingEntity entity) {
        return canDrown;
    }

    public boolean supportsBoating(Boat boat) {
        return supportsBoating;
    }

    public boolean supportsBoating(FluidState state, Boat boat) {
        return supportsBoating(boat);
    }

    public boolean shouldUpdateWhileBoating(FluidState state, Boat boat, Entity rider) {
        return !supportsBoating(state, boat);
    }

    public boolean canHydrate(Entity entity) {
        return canHydrate;
    }

    public SoundEvent getSound(Entity entity, SoundAction action) {
        return getSound(action);
    }

    /** Whether the rider may stay on the vehicle with its eyes in the fluid; only water asks the vehicle. */
    public boolean canRideVehicleUnder(Entity vehicle, Entity rider) {
        if (this == dev.universalcraft.forge.ForgeFluids.WATER_TYPE) return !vehicle.dismountsUnderwater();
        return true;
    }

    /* Level-based accessors. */

    /** The path type of a block of this fluid, or null to let the block decide. */
    public PathType getBlockPathType(FluidState state, BlockGetter level, BlockPos pos, Mob mob, boolean canFluidLog) {
        return pathType;
    }

    /** The path type next to a block of this fluid, or null to let the block decide. */
    public PathType getAdjacentBlockPathType(FluidState state, BlockGetter level, BlockPos pos, Mob mob, PathType originalType) {
        return adjacentPathType;
    }

    public boolean canExtinguish(FluidState state, BlockGetter getter, BlockPos pos) {
        return canExtinguish;
    }

    public boolean canHydrate(FluidState state, BlockGetter getter, BlockPos pos, BlockState source, BlockPos sourcePos) {
        return canHydrate;
    }

    public int getLightLevel(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getLightLevel();
    }

    public int getDensity(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getDensity();
    }

    public int getTemperature(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getTemperature();
    }

    public int getViscosity(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getViscosity();
    }

    public Component getDescription() {
        return Component.translatable(getDescriptionId());
    }

    public String getDescriptionId() {
        // Forge names an unnamed type after its registry id.
        return descriptionId != null ? descriptionId : dev.universalcraft.forge.ForgeFluids.defaultDescriptionId(this);
    }

    public int getLightLevel() {
        return lightLevel;
    }

    public int getDensity() {
        return density;
    }

    public int getTemperature() {
        return temperature;
    }

    public int getViscosity() {
        return viscosity;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public SoundEvent getSound(SoundAction action) {
        return sounds.get(action);
    }

    public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
        return canConvertToSource;
    }

    public SoundEvent getSound(Player player, BlockGetter getter, BlockPos pos, SoundAction action) {
        return getSound(action);
    }

    public boolean canConvertToSource(FluidStack stack) {
        return canConvertToSource;
    }

    public boolean canHydrate(FluidStack stack) {
        return canHydrate;
    }

    public SoundEvent getSound(FluidStack stack, SoundAction action) {
        return getSound(action);
    }

    public Component getDescription(FluidStack stack) {
        return Component.translatable(getDescriptionId(stack));
    }

    public String getDescriptionId(FluidStack stack) {
        return getDescriptionId();
    }

    public int getLightLevel(FluidStack stack) {
        return getLightLevel();
    }

    public int getDensity(FluidStack stack) {
        return getDensity();
    }

    public int getTemperature(FluidStack stack) {
        return getTemperature();
    }

    public int getViscosity(FluidStack stack) {
        return getViscosity();
    }

    public Rarity getRarity(FluidStack stack) {
        return getRarity();
    }

    public final boolean isAir() {
        return this == dev.universalcraft.forge.ForgeFluids.EMPTY_TYPE;
    }

    public final boolean isVanilla() {
        return dev.universalcraft.forge.ForgeFluids.isVanilla(this);
    }

    public ItemStack getBucket(FluidStack stack) {
        return dev.universalcraft.forge.ForgeGame.bucket(stack.getFluid());
    }

    public final boolean isLighterThanAir() {
        return density <= 0;
    }

    public boolean isVaporizedOnPlacement(Level level, BlockPos pos, FluidStack stack) {
        return level.dimensionType().ultraWarm()
                && (this == dev.universalcraft.forge.ForgeFluids.WATER_TYPE
                || getStateForPlacement(level, pos, stack).is(FluidTags.LAVA));
    }

    public void onVaporize(Player player, Level level, BlockPos pos, FluidStack stack) {
        SoundEvent sound = getSound(player, level, pos, SoundActions.FLUID_VAPORIZE);
        level.playSound(player, pos, sound != null ? sound : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
        for (int i = 0; i < 8; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + Math.random(), pos.getY() + Math.random(),
                    pos.getZ() + Math.random(), 0.0D, 0.0D, 0.0D);
        }
    }

    /** Where a mod's type hands over its client extensions; asked once, on the client, by IClientFluidTypeExtensions.of. */
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
    }

    public BlockState getBlockForFluidState(BlockAndTintGetter getter, BlockPos pos, FluidState state) {
        return state.createLegacyBlock();
    }

    public FluidState getStateForPlacement(BlockAndTintGetter getter, BlockPos pos, FluidStack stack) {
        return stack.getFluid().defaultFluidState();
    }

    public final boolean canBePlacedInLevel(BlockAndTintGetter getter, BlockPos pos, FluidState state) {
        return !getBlockForFluidState(getter, pos, state).isAir();
    }

    public final boolean canBePlacedInLevel(BlockAndTintGetter getter, BlockPos pos, FluidStack stack) {
        return canBePlacedInLevel(getter, pos, getStateForPlacement(getter, pos, stack));
    }

    public Object getRenderPropertiesInternal() {
        return net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions.of(this);
    }

    @Override
    public String toString() {
        return "FluidType[" + descriptionId + "]";
    }

    /** The parts of Forge's builder whose meaning this layer keeps. */
    public static final class Properties {
        private String descriptionId;
        private boolean canConvertToSource;
        private final Map<SoundAction, SoundEvent> sounds = new HashMap<>();
        private int lightLevel;
        private int density = 1000;
        private int temperature = 300;
        private int viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;
        // Forge's defaults: a fluid like water.
        private double motionScale = 0.014D;
        private boolean canPushEntity = true;
        private boolean canSwim = true;
        private boolean canDrown = true;
        private float fallDistanceModifier = 0.5F;
        private boolean canExtinguish = false;
        private boolean supportsBoating = false;
        private boolean canHydrate = false;
        private PathType pathType = PathType.WATER;
        private PathType adjacentPathType = PathType.WATER_BORDER;

        private Properties() { }

        public Properties motionScale(double motionScale) {
            this.motionScale = motionScale;
            return this;
        }

        public Properties canPushEntity(boolean canPushEntity) {
            this.canPushEntity = canPushEntity;
            return this;
        }

        public Properties canSwim(boolean canSwim) {
            this.canSwim = canSwim;
            return this;
        }

        public Properties canDrown(boolean canDrown) {
            this.canDrown = canDrown;
            return this;
        }

        public Properties fallDistanceModifier(float fallDistanceModifier) {
            this.fallDistanceModifier = fallDistanceModifier;
            return this;
        }

        public Properties canExtinguish(boolean canExtinguish) {
            this.canExtinguish = canExtinguish;
            return this;
        }

        public Properties supportsBoating(boolean supportsBoating) {
            this.supportsBoating = supportsBoating;
            return this;
        }

        public Properties canHydrate(boolean canHydrate) {
            this.canHydrate = canHydrate;
            return this;
        }

        public Properties pathType(PathType pathType) {
            this.pathType = pathType;
            return this;
        }

        public Properties adjacentPathType(PathType adjacentPathType) {
            this.adjacentPathType = adjacentPathType;
            return this;
        }

        public static Properties create() {
            return new Properties();
        }

        public Properties descriptionId(String descriptionId) {
            this.descriptionId = descriptionId;
            return this;
        }

        public Properties canConvertToSource(boolean canConvertToSource) {
            this.canConvertToSource = canConvertToSource;
            return this;
        }

        public Properties sound(SoundAction action, SoundEvent sound) {
            sounds.put(action, sound);
            return this;
        }

        public Properties lightLevel(int lightLevel) {
            this.lightLevel = lightLevel;
            return this;
        }

        public Properties density(int density) {
            this.density = density;
            return this;
        }

        public Properties temperature(int temperature) {
            this.temperature = temperature;
            return this;
        }

        public Properties viscosity(int viscosity) {
            this.viscosity = viscosity;
            return this;
        }

        public Properties rarity(Rarity rarity) {
            this.rarity = rarity;
            return this;
        }
    }
}
