package dev.universalcraft.shim;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * The 26.4 copy of C32Level (see the 1.21.10 one for what each method does), with the old forms under the names
 * the 26.4 translation gives them. 26.4 also:
 * <ul>
 * <li>has no biome zoom seed or debug flag in Level's constructor; both are dropped.</li>
 * <li>keeps time in clocks: clockManager() gives every clock the old level data's getDayTime() (a C32LevelData, else
 *     0), standing still (rate 0), as a level that never ticked its time did.</li>
 * <li>keeps weather out of level data: the constructor sets rain and thunder from the old isRaining()/isThundering(),
 *     as 1.20.1's Level did when it was made.</li>
 * <li>builds environment attributes as levels do (EnvironmentAttributeSystem's default layers), when first asked.</li>
 * <li>asks the level for its CardinalLighting instead of getShade(direction, shade): made from the old getShade with
 *     shading on (the game uses no factor when a face is not shaded). The level is also the client BlockAndTintGetter
 *     that the old BlockAndTintGetter became, which ClientLevel is and the block renderer takes.</li>
 * <li>has no gatherChunkSourceStats (debug text); kept as the old abstract method, which nothing calls now.</li>
 * </ul>
 */
public abstract class C32Level extends Level implements BlockAndTintGetter {
    private final TickRateManager universalcraft$tickRate = new TickRateManager();
    private final WorldBorder universalcraft$border = new WorldBorder();
    private ClockManager universalcraft$clocks;
    private EnvironmentAttributeSystem universalcraft$attributes;

    protected C32Level(WritableLevelData data, ResourceKey<Level> dimension, RegistryAccess registries, Holder<DimensionType> type,
                       Supplier<ProfilerFiller> profiler, boolean clientSide, boolean debug, long biomeZoomSeed, int maxChainedNeighborUpdates) {
        super(data, dimension, registries, type, clientSide, maxChainedNeighborUpdates);
        if (data instanceof C32LevelData old && old.isRaining()) {
            setRainLevel(1.0F);
            if (old.isThundering()) setThunderLevel(1.0F);
        }
    }

    // ---- the old forms, which the mod implements ----

    public abstract void playSeededSound(@Nullable Player except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    public abstract void playSeededSound(@Nullable Player except, Entity at, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    @Nullable
    public abstract MapItemSavedData getMapData(String key);

    public abstract void setMapData(String key, MapItemSavedData data);

    public abstract int getFreeMapId();

    public abstract void levelEvent(@Nullable Player except, int type, BlockPos pos, int data);

    public abstract void gameEvent(GameEvent event, Vec3 pos, GameEvent.Context context);

    @Override
    public abstract RecipeManager recipeAccess();

    public abstract float getShade(Direction direction, boolean shade);

    public abstract String gatherChunkSourceStats();

    // ---- Level's newer abstract methods ----

    @Override
    public void playSeededSound(@Nullable Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        playSeededSound(except instanceof Player p ? p : null, x, y, z, sound, source, volume, pitch, seed);
    }

    @Override
    public void playSeededSound(@Nullable Entity except, Entity at, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        playSeededSound(except instanceof Player p ? p : null, at, sound, source, volume, pitch, seed);
    }

    @Override
    public void levelEvent(@Nullable Entity except, int type, BlockPos pos, int data) {
        levelEvent(except instanceof Player p ? p : null, type, pos, data);
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
        gameEvent(event.value(), pos, context);
    }

    @Override
    @Nullable
    public MapItemSavedData getMapData(MapId id) {
        return getMapData(id.key());
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return new CardinalLighting(getShade(Direction.DOWN, true), getShade(Direction.UP, true), getShade(Direction.NORTH, true),
                getShade(Direction.SOUTH, true), getShade(Direction.WEST, true), getShade(Direction.EAST, true));
    }

    /**
     * What 1.20.1's LevelReader gave every level by default: the colour for the biome at the position, unblended
     * (ClientLevel blends; a plain level never did). 26.4's client BlockAndTintGetter has no default.
     */
    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return resolver.getColor(getBiome(pos).value(), pos.getX(), pos.getZ());
    }

    @Override
    public TickRateManager tickRateManager() {
        return universalcraft$tickRate;
    }

    @Override
    public Collection<EnderDragonPart> dragonParts() {
        return List.of();
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public WorldBorder getWorldBorder() {
        return universalcraft$border;
    }

    @Override
    public ClockManager clockManager() {
        if (universalcraft$clocks == null) universalcraft$clocks = new FixedClocks(this);
        return universalcraft$clocks;
    }

    @Override
    public EnvironmentAttributeSystem environmentAttributes() {
        if (universalcraft$attributes == null) universalcraft$attributes = EnvironmentAttributeSystem.builder().addDefaultLayers(this).build();
        return universalcraft$attributes;
    }

    @Override
    public LevelData.RespawnData getRespawnData() {
        return getLevelData().getRespawnData();
    }

    @Override
    public void setRespawnData(LevelData.RespawnData data) {
        if (getLevelData() instanceof WritableLevelData writable) writable.setSpawn(data);
    }

    @Override
    public void explode(@Nullable Entity source, @Nullable DamageSource damageSource, @Nullable ExplosionDamageCalculator calculator, double x, double y, double z,
                        float radius, boolean fire, ExplosionInteraction interaction, ParticleOptions small, ParticleOptions large,
                        WeightedList<ExplosionParticleInfo> blockParticles, Holder<SoundEvent> sound) {
        if (!isClientSide()) throw new UnsupportedOperationException("UniversalCraft: explosions in a server-side level of an old mod (" + getClass().getName() + ") are not supported");
    }

    /** Every clock at the old level data's day time, standing still. */
    private record FixedClocks(Level level) implements ClockManager {
        @Override
        public ClockInstance getInstance(Holder<WorldClock> clock) {
            long time = level.getLevelData() instanceof C32LevelData old ? old.getDayTime() : 0L;
            return new ClockInstance() {
                @Override
                public long totalTicks() {
                    return time;
                }

                @Override
                public float partialTick() {
                    return 0.0F;
                }

                @Override
                public float rate() {
                    return 0.0F;
                }

                @Override
                public boolean isPaused() {
                    return true;
                }
            };
        }
    }
}
