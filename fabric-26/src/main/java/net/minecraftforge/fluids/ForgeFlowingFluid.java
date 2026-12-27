// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.fluids;

import dev.universalcraft.fluids26.FluidSame;
import dev.universalcraft.shim.Fluids3Flowing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.SoundActions;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Forge 1.20.1's flowing fluid on 26.4. 26.4 made each of its own flowing fluids one object whose states carry SOURCE
 * and LEVEL; Forge mods make two objects, a {@link Source} and a {@link Flowing}, register both, compare them with
 * {@code ==} and list both in tags. This class keeps Forge's two objects and Forge's own state properties: the source's
 * states have only FALLING, the flowing one's FALLING and LEVEL (1 to 8), as on 1.20.1; neither has 26.4's SOURCE.
 * The game reaches them only through the methods overridden here, which cross between the two objects as 1.20.1's
 * getSource/getFlowing did: getSource() is the source object's state, getFlowing(n) the flowing object's, falling when
 * n is 8 (26.4's own rule for its fluids, and what 1.20.1's game asked for in the same places).
 *
 * <p>Where 26.4's game compares fluids with {@code FluidState.is(fluid)} (FlowingFluid's spreading, LiquidBlock and
 * the fluid renderer), the fluids26 mixins ask {@link #isSame} instead, as 1.20.1's game did; FluidSameMixin gives every
 * fluid Forge's isSame, which for the game's own fluids is {@code ==}.
 */
public abstract class ForgeFlowingFluid extends Fluids3Flowing {
    /** 1.20.1's FlowingFluid.FALLING, which 26.4 dropped (the two-object base's; mods reach it through Fluids26.falling). */
    public static final BooleanProperty FALLING = Fluids3Flowing.FALLING;

    private final Supplier<? extends FluidType> fluidType;
    private final Supplier<? extends Fluid> flowing;
    private final Supplier<? extends Fluid> still;
    private final Supplier<? extends Item> bucket;
    private final Supplier<? extends LiquidBlock> block;
    private final int slopeFindDistance;
    private final int levelDecreasePerBlock;
    private final float explosionResistance;
    private final int tickRate;

    protected ForgeFlowingFluid(Properties properties) {
        super(Fluid.Properties.of().explosionResistance(properties.explosionResistance));
        this.fluidType = properties.fluidType;
        this.flowing = properties.flowingFluid;
        this.still = properties.stillFluid;
        this.bucket = properties.bucket;
        this.block = properties.block;
        this.slopeFindDistance = properties.slopeFindDistance;
        this.levelDecreasePerBlock = properties.levelDecreasePerBlock;
        this.explosionResistance = properties.explosionResistance;
        this.tickRate = properties.tickRate;
    }

    /**
     * The pair, from the properties; Fluids3Flowing (the two-object base also used for other mods' older flowing
     * fluids) keeps FALLING on the states and answers getSource(), getFlowing(n) and isFalling from it.
     */
    @Override
    protected Fluid universalcraft$pairedSource() {
        return still.get();
    }

    @Override
    protected Fluid universalcraft$pairedFlowing() {
        return flowing.get();
    }

    /** Forge's answer; its game asks the fluid type instead, per neighbouring source (FluidsSourceMixin). */
    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return slopeFindDistance;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return levelDecreasePerBlock;
    }

    /** Forge's bucket, asked when needed, as 26.4's fluids give theirs: by its registry key. */
    @Override
    public ResourceKey<Item> getBucket() {
        Item item = bucket != null ? bucket.get() : Items.AIR;
        return BuiltInRegistries.ITEM.getResourceKey(item).orElseGet(() -> BuiltInRegistries.ITEM.getResourceKey(Items.AIR).orElseThrow());
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        // Forge's own default, taken from water.
        return direction == Direction.DOWN && !isSame(other.getType());
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return tickRate;
    }

    @Override
    protected float getExplosionResistance() {
        return explosionResistance;
    }

    /**
     * 26.4 multiplies an entity's fall distance by the smallest multiplier of the fluids it touches (unset: 0, which
     * would cancel every fall). Forge scaled it instead by the fluid type's fall distance modifier, once a tick
     * (ForgeEntityFluids), so the game's own multiplier stays neutral here.
     */
    @Override
    public float getFallDistanceMultiplier() {
        return 1.0F;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        if (block != null) return block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
        return Blocks.AIR.defaultBlockState();
    }

    /** Forge's isSame; overrides the one FluidSameMixin gives every fluid. */
    @Override
    public boolean isSame(Fluid other) {
        return other == still.get() || other == flowing.get();
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.ofNullable(getFluidType().getSound(SoundActions.BUCKET_FILL));
    }

    /** Overrides UniversalCraft's Fluid.getFluidType (FluidTypeMixin), as Forge's class overrides its own. */
    public FluidType getFluidType() {
        return fluidType.get();
    }

    /** Forge's isSame for any two fluids, the receiver's override deciding. */
    public static boolean same(Fluid a, Fluid b) {
        return ((FluidSame) a).isSame(b);
    }

    public static class Flowing extends ForgeFlowingFluid {
        public Flowing(Properties properties) {
            super(properties);
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }

    public static class Source extends ForgeFlowingFluid {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    public static class Properties {
        private final Supplier<? extends FluidType> fluidType;
        private final Supplier<? extends Fluid> stillFluid;
        private final Supplier<? extends Fluid> flowingFluid;
        private Supplier<? extends Item> bucket;
        private Supplier<? extends LiquidBlock> block;
        private int slopeFindDistance = 4;
        private int levelDecreasePerBlock = 1;
        private float explosionResistance = 1;
        private int tickRate = 5;

        public Properties(Supplier<? extends FluidType> fluidType, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
            this.fluidType = fluidType;
            this.stillFluid = still;
            this.flowingFluid = flowing;
        }

        public Properties bucket(Supplier<? extends Item> bucket) {
            this.bucket = bucket;
            return this;
        }

        public Properties block(Supplier<? extends LiquidBlock> block) {
            this.block = block;
            return this;
        }

        public Properties slopeFindDistance(int slopeFindDistance) {
            this.slopeFindDistance = slopeFindDistance;
            return this;
        }

        public Properties levelDecreasePerBlock(int levelDecreasePerBlock) {
            this.levelDecreasePerBlock = levelDecreasePerBlock;
            return this;
        }

        public Properties explosionResistance(float explosionResistance) {
            this.explosionResistance = explosionResistance;
            return this;
        }

        public Properties tickRate(int tickRate) {
            this.tickRate = tickRate;
            return this;
        }
    }
}
