package dev.universalcraft.shim;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * ("extend" rule). Holds the 1.20.1 fields and methods under the names the mods' code uses on 26.4, the 1.20.1 Mojang names;
 * the main copy has the intermediary ones. Players' knockback goes out as a motion packet, as 26.4 sends it. The work is in T7Explosions.
 */
public class OldExplosion implements T7Explosions.Old {
    private static final ExplosionDamageCalculator DEFAULT_CALCULATOR = new ExplosionDamageCalculator();

    /** fire */
    public final boolean fire;
    private final Explosion.BlockInteraction universalcraft$interaction;
    private final RandomSource universalcraft$random = RandomSource.create();
    /** level */
    public final Level level;
    /** x */
    public final double x;
    /** y */
    public final double y;
    /** z */
    public final double z;
    /** source */
    @Nullable public final Entity source;
    /** radius */
    public final float radius;
    private final DamageSource universalcraft$damageSource;
    /** damageCalculator */
    public final ExplosionDamageCalculator damageCalculator;
    /** toBlow */
    public final ObjectArrayList<BlockPos> toBlow = new ObjectArrayList<>();
    /** hitPlayers */
    public final Map<Player, Vec3> hitPlayers = new HashMap<>() {
        @Override
        public Vec3 put(Player player, Vec3 knockback) {
            if (player instanceof ServerPlayer p) p.connection.send(new ClientboundAddEntityMotionPacket(p.getId(), knockback));
            return super.put(player, knockback);
        }
    };

    public OldExplosion(Level level, @Nullable Entity source, @Nullable DamageSource damageSource, @Nullable ExplosionDamageCalculator calculator,
                        double x, double y, double z, float radius, boolean fire, Explosion.BlockInteraction interaction) {
        this.level = level;
        this.source = source;
        this.radius = radius;
        this.x = x;
        this.y = y;
        this.z = z;
        this.fire = fire;
        this.universalcraft$interaction = interaction;
        this.universalcraft$damageSource = damageSource == null ? Explosion.getDefaultDamageSource(level, source) : damageSource;
        this.damageCalculator = calculator != null ? calculator : source == null ? DEFAULT_CALCULATOR : new EntityBasedExplosionDamageCalculator(source);
    }

    /** explode() */
    public void explode() {
        T7Explosions.explode(this);
    }

    /** finalizeExplosion(spawnParticles) */
    public void finalizeExplosion(boolean particles) {
        T7Explosions.finalizeExplosion(this, particles, interactsWithBlocks());
    }

    /** interactsWithBlocks() */
    public boolean interactsWithBlocks() {
        return universalcraft$interaction != Explosion.BlockInteraction.KEEP;
    }

    /** getDamageSource() */
    public DamageSource getDamageSource() {
        return universalcraft$damageSource;
    }

    /** getHitPlayers() */
    public Map<Player, Vec3> getHitPlayers() {
        return hitPlayers;
    }

    /** getToBlow() */
    public List<BlockPos> getToBlow() {
        return toBlow;
    }

    /** clearToBlow() */
    public void clearToBlow() {
        toBlow.clear();
    }

    /** Forge's getPosition(). */
    public Vec3 getPosition() {
        return new Vec3(x, y, z);
    }

    /** The game asks this of explosions on the server only; a 1.20.1 explosion could also run on a client level. */
    @Override
    public ServerLevel level() {
        return (ServerLevel) level;
    }

    @Override
    public Explosion.BlockInteraction getBlockInteraction() {
        return universalcraft$interaction;
    }

    @Override
    public @Nullable LivingEntity getIndirectSourceEntity() {
        return Explosion.getIndirectSourceEntity(source);
    }

    @Override
    public @Nullable Entity getDirectSourceEntity() {
        return source;
    }

    @Override
    public float radius() {
        return radius;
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
        return source == null || !source.isInWater();
    }

    @Override public Level universalcraft$level() { return level; }
    @Override public Vec3 universalcraft$center() { return getPosition(); }
    @Override public float universalcraft$radius() { return radius; }
    @Override public @Nullable Entity universalcraft$source() { return source; }
    @Override public DamageSource universalcraft$damageSource() { return universalcraft$damageSource; }
    @Override public ExplosionDamageCalculator universalcraft$calculator() { return damageCalculator; }
    @Override public ObjectArrayList<BlockPos> universalcraft$toBlow() { return toBlow; }
    @Override public Map<Player, Vec3> universalcraft$hitPlayers() { return hitPlayers; }
    @Override public boolean universalcraft$fire() { return fire; }
    @Override public RandomSource universalcraft$random() { return universalcraft$random; }
}
