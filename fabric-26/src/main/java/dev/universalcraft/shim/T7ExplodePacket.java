package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Optional;

/**
 * The 1.20.1 ClientboundExplodePacket(x, y, z, radius, toBlow, knockback). Its client made the sound and the
 * particles of an explosion that blows blocks (the emitter from radius 2 up) and pushed the player. On 26.4 the
 * push goes out on its own (OldExplosion.hitPlayers), so the knockback is not used here.
 */
public final class T7ExplodePacket {
    private T7ExplodePacket() { }

    private static WeightedList<ExplosionParticleInfo> blockParticles;

    public static ClientboundExplodePacket explodePacket(double x, double y, double z, float radius, List<BlockPos> toBlow, @Nullable Vec3 knockback) {
        return new ClientboundExplodePacket(new Vec3(x, y, z), radius, toBlow.size(),
                Optional.<net.minecraft.core.particles.ParticleOptions>of(radius >= 2.0F ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION), Optional.<net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>>of(SoundEvents.GENERIC_EXPLODE), blockParticles());
    }

    /** The block particles of the game's own explosions, a private constant of Level, found by its type. */
    @SuppressWarnings("unchecked")
    static WeightedList<ExplosionParticleInfo> blockParticles() {
        if (blockParticles == null) {
            WeightedList<ExplosionParticleInfo> found = WeightedList.of();
            for (Field f : Level.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.getType() == WeightedList.class) {
                    try {
                        f.setAccessible(true);
                        found = (WeightedList<ExplosionParticleInfo>) f.get(null);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        // keep none
                    }
                    break;
                }
            }
            blockParticles = found;
        }
        return blockParticles;
    }

    /** The sound a 1.20.1 explosion made on a client level. */
    public static void clientSound(net.minecraft.world.level.Level level, Vec3 c) {
        level.playLocalSound(c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 4.0F,
                (1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2F) * 0.7F, false);
    }}
