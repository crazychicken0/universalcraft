package dev.universalcraft.shim;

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

import net.minecraft.world.DifficultyInstance;

/**
 * What a 1.21.1 NeoForge mod's own Level subclass extends instead of Level ("extend" in neo1211-26.rules), such as
 * the wrapped and virtual levels that moving structures and previews are built in. It keeps 1.21.1's constructor and
 * the 1.21.1 forms of methods whose parameters changed, under their 26.4 names, and gives Level's newer abstract
 * methods what 1.21.1's Level did itself, or has them call the old forms. 26.4 keeps neither a biome zoom seed nor a
 * debug flag in Level, so both are dropped.
 */
public abstract class N21Level extends Level {
    private final TickRateManager universalcraft$tickRate = new TickRateManager();
    private final WorldBorder universalcraft$border = new WorldBorder();
    private ClockManager universalcraft$clocks;
    private EnvironmentAttributeSystem universalcraft$attributes;

    protected N21Level(WritableLevelData data, ResourceKey<Level> dimension, RegistryAccess registries, Holder<DimensionType> type,
                       Supplier<ProfilerFiller> profiler, boolean clientSide, boolean debug, long biomeZoomSeed, int maxChainedNeighborUpdates) {
        super(data, dimension, registries, type, clientSide, maxChainedNeighborUpdates);
    }

    // ---- the 1.21.1 forms, which the mod implements ----

    public abstract void playSeededSound(@Nullable Player except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    public abstract void playSeededSound(@Nullable Player except, Entity at, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    public abstract void levelEvent(@Nullable Player except, int type, BlockPos pos, int data);

    @Override
    public abstract RecipeManager recipeAccess();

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

    /** A default of every level in 1.21.1; server levels now have to say it themselves. */
    public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
        return new DifficultyInstance(getDifficulty(), getGameTime(), 0L, 0.0F);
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

    /** A level of a mod's own never ran its time: every clock stands at the start. */
    @Override
    public ClockManager clockManager() {
        if (universalcraft$clocks == null) universalcraft$clocks = new C32Level.FixedClocks(this);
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
        if (!isClientSide()) throw new UnsupportedOperationException("UniversalCraft: explosions in a mod's own server-side level (" + getClass().getName() + ") are not supported");
    }
}
