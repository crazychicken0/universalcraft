package dev.universalcraft.shim;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The 1.20.1 explosion, for mods' classes that extended net.minecraft.world.level.Explosion (an interface now, see
 * OldExplosion): what its explode() and finalizeExplosion() did, written against the game's current pieces. Both
 * copies of OldExplosion hand their state over through {@link Old}.
 */
public final class T7Explosions {
    private T7Explosions() { }

    /** An OldExplosion's 1.20.1 state; the names keep clear of the 1.20.1 names of either copy. */
    public interface Old extends Explosion {
        Level universalcraft$level();

        Vec3 universalcraft$center();

        float universalcraft$radius();

        @Nullable Entity universalcraft$source();

        DamageSource universalcraft$damageSource();

        ExplosionDamageCalculator universalcraft$calculator();

        ObjectArrayList<BlockPos> universalcraft$toBlow();

        Map<Player, Vec3> universalcraft$hitPlayers();

        boolean universalcraft$fire();

        RandomSource universalcraft$random();
    }

    /** The 1.20.1 Explosion.explode(): the exploded blocks from 16x16x16 rays, then the entities hurt and pushed. */
    public static void explode(Old e) {
        Level level = e.universalcraft$level();
        Vec3 c = e.universalcraft$center();
        level.gameEvent(e.universalcraft$source(), net.minecraft.world.level.gameevent.GameEvent.EXPLODE, c);
        Set<BlockPos> set = new HashSet<>();
        for (int j = 0; j < 16; ++j) {
            for (int k = 0; k < 16; ++k) {
                for (int l = 0; l < 16; ++l) {
                    if (j != 0 && j != 15 && k != 0 && k != 15 && l != 0 && l != 15) continue;
                    double dx = j / 15.0F * 2.0F - 1.0F, dy = k / 15.0F * 2.0F - 1.0F, dz = l / 15.0F * 2.0F - 1.0F;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx /= len;
                    dy /= len;
                    dz /= len;
                    float power = e.universalcraft$radius() * (0.7F + level.getRandom().nextFloat() * 0.6F);
                    double x = c.x, y = c.y, z = c.z;
                    for (; power > 0.0F; power -= 0.22500001F) {
                        BlockPos pos = BlockPos.containing(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        FluidState fluid = level.getFluidState(pos);
                        if (!level.isInWorldBounds(pos)) break;
                        var resistance = e.universalcraft$calculator().getBlockExplosionResistance(e, level, pos, state, fluid);
                        if (resistance.isPresent()) power -= (resistance.get() + 0.3F) * 0.3F;
                        if (power > 0.0F && e.universalcraft$calculator().shouldBlockExplode(e, level, pos, state, power)) set.add(pos);
                        x += dx * 0.3F;
                        y += dy * 0.3F;
                        z += dz * 0.3F;
                    }
                }
            }
        }
        e.universalcraft$toBlow().addAll(set);
        float size = e.universalcraft$radius() * 2.0F;
        List<Entity> list = level.getEntities(e.universalcraft$source(), new AABB(Mth.floor(c.x - size - 1.0), Mth.floor(c.y - size - 1.0),
                Mth.floor(c.z - size - 1.0), Mth.floor(c.x + size + 1.0), Mth.floor(c.y + size + 1.0), Mth.floor(c.z + size + 1.0)));
        ForgeEventFactory.onExplosionDetonate(level, e, list, size);
        for (Entity entity : list) {
            if (ignoresExplosions(entity)) continue;
            double dist = Math.sqrt(entity.distanceToSqr(c)) / size;
            if (dist > 1.0) continue;
            double dx = entity.getX() - c.x, dy = (entity instanceof PrimedTnt ? entity.getY() : entity.getEyeY()) - c.y, dz = entity.getZ() - c.z;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len == 0.0) continue;
            dx /= len;
            dy /= len;
            dz /= len;
            double seen = ServerExplosion.getSeenPercent(c, entity);
            double impact = (1.0 - dist) * seen;
            if (level instanceof ServerLevel server) {
                entity.hurtServer(server, e.universalcraft$damageSource(), (float) (int) ((impact * impact + impact) / 2.0 * 7.0 * size + 1.0));
            }
            double push = entity instanceof LivingEntity living ? knockbackAfterDampener(living, impact) : impact;
            Vec3 v = new Vec3(dx * push, dy * push, dz * push);
            entity.setDeltaMovement(entity.getDeltaMovement().add(v));
            if (entity instanceof Player p && !p.isSpectator() && (!p.isCreative() || !p.getAbilities().flying)) e.universalcraft$hitPlayers().put(p, v);
        }
    }

    /**
     * The 1.20.1 Explosion.finalizeExplosion(spawnParticles) on the server: each block to blow hears onExplosionHit,
     * which drops its loot and removes it, then drops are popped merged and fire is set. On a client level the game
     * no longer runs explosions; there only the sound and particles are made, as the 1.20.1 client did.
     */
    public static void finalizeExplosion(Old e, boolean particles, boolean interactsWithBlocks) {
        Level level = e.universalcraft$level();
        Vec3 c = e.universalcraft$center();
        if (level.isClientSide()) T7ExplodePacket.clientSound(level, c);
        if (particles) {
            var type = e.universalcraft$radius() >= 2.0F && interactsWithBlocks
                    ? net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER : net.minecraft.core.particles.ParticleTypes.EXPLOSION;
            level.addParticle(type, c.x, c.y, c.z, 1.0, 0.0, 0.0);
        }
        ObjectArrayList<BlockPos> toBlow = e.universalcraft$toBlow();
        if (interactsWithBlocks && level instanceof ServerLevel server) {
            List<Drop> drops = new ArrayList<>();
            // As Util.shuffle.
            for (int i = toBlow.size(); i > 1; i--) toBlow.set(i - 1, toBlow.set(level.getRandom().nextInt(i), toBlow.get(i - 1)));
            for (BlockPos pos : toBlow) {
                BlockPos at = pos.immutable();
                server.getBlockState(at).onExplosionHit(server, at, e, (stack, where) -> addDrop(drops, stack, where));
            }
            for (Drop d : drops) Block.popResource(level, d.pos, d.stack);
        }
        if (e.universalcraft$fire() && level instanceof ServerLevel) {
            for (BlockPos pos : toBlow) {
                if (e.universalcraft$random().nextInt(3) == 0 && level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolidRender()) {
                    level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
                }
            }
        }
    }

    private static final class Drop {
        ItemStack stack;
        final BlockPos pos;

        Drop(ItemStack stack, BlockPos pos) {
            this.stack = stack;
            this.pos = pos;
        }
    }

    /** As 1.20.1 Explosion.addBlockDrops: a drop joins an earlier mergeable one while that has fewer than 16. */
    private static void addDrop(List<Drop> drops, ItemStack stack, BlockPos pos) {
        for (Drop d : drops) {
            if (ItemEntity.areMergable(d.stack, stack)) {
                d.stack = ItemEntity.merge(d.stack, stack, 16);
                if (stack.isEmpty()) return;
            }
        }
        drops.add(new Drop(stack, pos));
    }

    /**
     * 1.20.1 ProtectionEnchantment.getExplosionKnockbackAfterDampener: knockback less 15% per level of blast
     * protection. Blast protection now gives that as the explosion knockback resistance attribute.
     */
    public static double knockbackAfterDampener(LivingEntity entity, double knockback) {
        double resistance = entity.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE);
        return knockback * Math.max(0.0, Math.min(1.0, 1.0 - resistance));
    }

    /**
     * 1.20.1 Entity.ignoreExplosion(), which took no explosion: asked now of a plain explosion with no source on the
     * entity's level, which does affect block-like entities (as every 1.20.1 explosion did).
     */
    public static boolean ignoresExplosions(Entity entity) {
        if (!(entity.level() instanceof ServerLevel server)) return false;
        return entity.ignoreExplosion(new Plain(server, entity.position()));
    }

    /** 1.20.1 Level.explode(source, x, y, z, radius, interaction), which returned the explosion; now nothing does. */
    @Nullable
    public static Explosion levelExplode(Level level,@Nullable Entity source, double x, double y, double z, float radius, Level.ExplosionInteraction interaction) {
        level.explode(source, x, y, z, radius, interaction);
        return null;
    }

    /** Forge's BlockState.getExplosionResistance(level, pos, explosion); its default is the block's resistance. */
    public static float blockResistance(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getBlock().getExplosionResistance();
    }

    /** Forge's FluidState.getExplosionResistance(level, pos, explosion); its default is the fluid's. */
    public static float fluidResistance(FluidState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getExplosionResistance();
    }

    /** A sourceless explosion that only answers questions. */
    record Plain(ServerLevel level, Vec3 center) implements Explosion {
        @Override
        public BlockInteraction getBlockInteraction() {
            return BlockInteraction.DESTROY;
        }

        @Override
        public @Nullable LivingEntity getIndirectSourceEntity() {
            return null;
        }

        @Override
        public @Nullable Entity getDirectSourceEntity() {
            return null;
        }

        @Override
        public float radius() {
            return 0.0F;
        }

        @Override
        public boolean canTriggerBlocks() {
            return false;
        }

        @Override
        public boolean shouldAffectBlocklikeEntities() {
            return true;
        }
    }
}
