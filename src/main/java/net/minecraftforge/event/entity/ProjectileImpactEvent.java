// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.event.entity;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * A projectile about to hit something (ForgeEventFactory.onProjectileImpact, from T7ProjectileImpactMixin at
 * Projectile.hitTargetOrDeflectSelf). The result says what happens instead; cancelling is STOP_AT_CURRENT_NO_DAMAGE.
 */
@Cancelable
public class ProjectileImpactEvent extends EntityEvent {
    private final HitResult ray;
    private final Projectile projectile;
    private ImpactResult result = ImpactResult.DEFAULT;

    public ProjectileImpactEvent(Projectile projectile, HitResult ray) {
        super(projectile);
        this.ray = ray;
        this.projectile = projectile;
    }

    @Override
    public void setCanceled(boolean canceled) {
        super.setCanceled(canceled);
        if (canceled) result = ImpactResult.STOP_AT_CURRENT_NO_DAMAGE;
    }

    public HitResult getRayTraceResult() {
        return ray;
    }

    public Projectile getProjectile() {
        return projectile;
    }

    public void setImpactResult(ImpactResult result) {
        this.result = result;
        if (result == ImpactResult.STOP_AT_CURRENT_NO_DAMAGE) super.setCanceled(true);
    }

    public ImpactResult getImpactResult() {
        return result;
    }

    public enum ImpactResult {
        /** The projectile hits as usual. */
        DEFAULT,
        /** It goes through the entity it hit, which is not hurt. */
        SKIP_ENTITY,
        /** Hits, then is removed. */
        STOP_AT_CURRENT,
        /** Removed without hitting. */
        STOP_AT_CURRENT_NO_DAMAGE
    }
}