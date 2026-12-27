package dev.universalcraft.shim;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What mods' explosions extend instead of the 1.20.1 class net.minecraft.world.level.Explosion, an interface now
 * ("extend" rule). Holds the 1.20.1 fields and methods under the names the mods' code uses on 1.21.10, which are the
 * 1.20.1 intermediary names; fabric-26 has its own copy with the 26.4 names. The work is in T7Explosions.
 */
public class OldExplosion implements T7Explosions.Old {
    private static final ExplosionDamageCalculator DEFAULT_CALCULATOR = new ExplosionDamageCalculator();

    /** fire */
    public final boolean field_9186;
    private final Explosion.BlockInteraction universalcraft$interaction;
    private final RandomSource universalcraft$random = RandomSource.create();
    /** level */
    public final Level field_9187;
    /** x */
    public final double field_9195;
    /** y */
    public final double field_9192;
    /** z */
    public final double field_9189;
    /** source */
    @Nullable public final Entity field_9185;
    /** radius */
    public final float field_9190;
    private final DamageSource universalcraft$damageSource;
    /** damageCalculator */
    public final ExplosionDamageCalculator field_25400;
    /** toBlow */
    public final ObjectArrayList<BlockPos> field_9188 = new ObjectArrayList<>();
    /** hitPlayers */
    public final Map<Player, Vec3> field_9194 = new HashMap<>();

    public OldExplosion(Level level, @Nullable Entity source, @Nullable DamageSource damageSource, @Nullable ExplosionDamageCalculator calculator,
                        double x, double y, double z, float radius, boolean fire, Explosion.BlockInteraction interaction) {
        this.field_9187 = level;
        this.field_9185 = source;
        this.field_9190 = radius;
        this.field_9195 = x;
        this.field_9192 = y;
        this.field_9189 = z;
        this.field_9186 = fire;
        this.universalcraft$interaction = interaction;
        this.universalcraft$damageSource = damageSource == null ? Explosion.getDefaultDamageSource(level, source) : damageSource;
        this.field_25400 = calculator != null ? calculator : source == null ? DEFAULT_CALCULATOR : new EntityBasedExplosionDamageCalculator(source);
    }

    /** explode() */
    public void method_8348() {
        T7Explosions.explode(this);
    }

    /** finalizeExplosion(spawnParticles) */
    public void method_8350(boolean particles) {
        T7Explosions.finalizeExplosion(this, particles, method_46667());
    }

    /** interactsWithBlocks() */
    public boolean method_46667() {
        return universalcraft$interaction != Explosion.BlockInteraction.KEEP;
    }

    /** getDamageSource() */
    public DamageSource method_8349() {
        return universalcraft$damageSource;
    }

    /** getHitPlayers() */
    public Map<Player, Vec3> method_8351() {
        return field_9194;
    }

    /** getToBlow() */
    public List<BlockPos> method_8346() {
        return field_9188;
    }

    /** clearToBlow() */
    public void method_8352() {
        field_9188.clear();
    }

    /** Forge's getPosition(). */
    public Vec3 getPosition() {
        return new Vec3(field_9195, field_9192, field_9189);
    }

    /** The game asks this of explosions on the server only; a 1.20.1 explosion could also run on a client level. */
    @Override
    public ServerLevel level() {
        return (ServerLevel) field_9187;
    }

    @Override
    public Explosion.BlockInteraction getBlockInteraction() {
        return universalcraft$interaction;
    }

    @Override
    public @Nullable LivingEntity getIndirectSourceEntity() {
        return Explosion.getIndirectSourceEntity(field_9185);
    }

    @Override
    public @Nullable Entity getDirectSourceEntity() {
        return field_9185;
    }

    @Override
    public float radius() {
        return field_9190;
    }

    @Override
    public Vec3 center() {
        return getPosition();
    }

    @Override
    public boolean canTriggerBlocks() {
        return universalcraft$interaction == Explosion.BlockInteraction.TRIGGER_BLOCK;
    }

    /** 1.20.1 explosions hurt block-like entities (item frames, armor stands) unless their source was in water. */
    @Override
    public boolean shouldAffectBlocklikeEntities() {
        return field_9185 == null || !field_9185.isInWater();
    }

    @Override public Level universalcraft$level() { return field_9187; }
    @Override public Vec3 universalcraft$center() { return getPosition(); }
    @Override public float universalcraft$radius() { return field_9190; }
    @Override public @Nullable Entity universalcraft$source() { return field_9185; }
    @Override public DamageSource universalcraft$damageSource() { return universalcraft$damageSource; }
    @Override public ExplosionDamageCalculator universalcraft$calculator() { return field_25400; }
    @Override public ObjectArrayList<BlockPos> universalcraft$toBlow() { return field_9188; }
    @Override public Map<Player, Vec3> universalcraft$hitPlayers() { return field_9194; }
    @Override public boolean universalcraft$fire() { return field_9186; }
    @Override public RandomSource universalcraft$random() { return universalcraft$random; }
}
