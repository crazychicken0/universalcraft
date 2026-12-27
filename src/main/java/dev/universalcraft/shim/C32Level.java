package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.FuelValues;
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
 * What a 1.20.1 mod's own Level subclass extends instead of Level ("&lt;1.20.2 extend" in client32.rules), such as
 * Mantle's TemplateLevel, the fake level the guide book draws its 3D structures from. It keeps 1.20.1's constructor
 * (the profiler supplier is dropped: the profiler is global now) and the 1.20.1 forms of the methods a subclass had to
 * implement, under their 1.20.1 intermediary names (fabric-26 has its own copy with the 26.4 names). Level's newer
 * abstract methods are implemented with what 1.20.1's Level did itself, or call the old forms:
 * <ul>
 * <li>playSeededSound / levelEvent with an entity: the old forms took the player to leave out; any other entity
 *     cannot be left out of a player list, so they get null.</li>
 * <li>gameEvent with a holder: the old form took the event itself.</li>
 * <li>getMapData(MapId): the old form took the map's key ("map_" + id), which MapId.key() gives.</li>
 * <li>recipeAccess(): the old getRecipeManager() (same intermediary name, returning RecipeManager, which is a
 *     RecipeAccess) answers it. The 26.4 copy declares it as the covariant override.</li>
 * <li>setMapData(String, data) and getFreeMapId(): kept as the old abstract methods. The game asks them only of a
 *     ServerLevel now (MapItem.create), which a direct Level subclass never is.</li>
 * <li>tickRateManager, dragonParts, sea level 63, world border, potion brewing and fuel values: per level, as 1.20.1's
 *     Level made them (a fresh tick rate manager, no dragon parts, a default border, the vanilla brewing mixes and
 *     burn times for the level's features). The respawn data is the level data's.</li>
 * <li>explode: on a client-side level it does what ClientLevel does, nothing (explosions are the server's). A
 *     server-side direct subclass throws, since 1.20.1's explosion logic is not reproduced here.</li>
 * </ul>
 */
public abstract class C32Level extends Level {
    private final TickRateManager universalcraft$tickRate = new TickRateManager();
    private final WorldBorder universalcraft$border = new WorldBorder();
    private PotionBrewing universalcraft$brewing;
    private FuelValues universalcraft$fuel;

    protected C32Level(WritableLevelData data, ResourceKey<Level> dimension, RegistryAccess registries, Holder<DimensionType> type,
                       Supplier<ProfilerFiller> profiler, boolean clientSide, boolean debug, long biomeZoomSeed, int maxChainedNeighborUpdates) {
        super(data, dimension, registries, type, clientSide, debug, biomeZoomSeed, maxChainedNeighborUpdates);
    }

    // ---- the 1.20.1 forms (intermediary names), which the mod implements ----

    /** playSeededSound(Player except, x, y, z, Holder sound, source, volume, pitch, seed) */
    public abstract void method_8465(@Nullable Player except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    /** playSeededSound(Player except, Entity at, Holder sound, source, volume, pitch, seed) */
    public abstract void method_8449(@Nullable Player except, Entity at, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed);

    /** getMapData(String key) */
    @Nullable
    public abstract MapItemSavedData method_17891(String key);

    /** setMapData(String key, data) */
    public abstract void method_17890(String key, MapItemSavedData data);

    /** getFreeMapId() */
    public abstract int method_17889();

    /** levelEvent(Player except, type, pos, data) */
    public abstract void method_8444(@Nullable Player except, int type, BlockPos pos, int data);

    /** gameEvent(GameEvent, Vec3, Context) */
    public abstract void method_32888(GameEvent event, Vec3 pos, GameEvent.Context context);

    /** getRecipeManager(), now recipeAccess(): the same intermediary name with the old return type. */
    public abstract RecipeManager method_8433();

    // ---- Level's newer abstract methods ----

    @Override
    public void playSeededSound(@Nullable Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        method_8465(except instanceof Player p ? p : null, x, y, z, sound, source, volume, pitch, seed);
    }

    @Override
    public void playSeededSound(@Nullable Entity except, Entity at, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
        method_8449(except instanceof Player p ? p : null, at, sound, source, volume, pitch, seed);
    }

    @Override
    public void levelEvent(@Nullable Entity except, int type, BlockPos pos, int data) {
        method_8444(except instanceof Player p ? p : null, type, pos, data);
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
        method_32888(event.value(), pos, context);
    }

    @Override
    @Nullable
    public MapItemSavedData getMapData(MapId id) {
        return method_17891(id.key());
    }

    @Override
    public RecipeAccess recipeAccess() {
        return method_8433();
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
    public PotionBrewing potionBrewing() {
        if (universalcraft$brewing == null) universalcraft$brewing = PotionBrewing.bootstrap(enabledFeatures());
        return universalcraft$brewing;
    }

    @Override
    public FuelValues fuelValues() {
        if (universalcraft$fuel == null) universalcraft$fuel = FuelValues.vanillaBurnTimes(registryAccess(), enabledFeatures());
        return universalcraft$fuel;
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
}
