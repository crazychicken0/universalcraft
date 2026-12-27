package dev.universalcraft.forge.mixin7;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's ProjectileImpactEvent, as any projectile is about to hit something (every projectile goes through
 * hitTargetOrDeflectSelf now). SKIP_ENTITY lets it pass an entity, STOP_AT_CURRENT removes it after the hit and
 * STOP_AT_CURRENT_NO_DAMAGE (or cancelling) removes it without one.
 */
@Mixin(Projectile.class)
abstract class T7ProjectileImpactMixin {
    @Unique private boolean universalcraft$stop;

    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void universalcraft$impact(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (hit.getType() == HitResult.Type.MISS) return;
        Projectile self = (Projectile) (Object) this;
        ProjectileImpactEvent event = new ProjectileImpactEvent(self, hit);
        MinecraftForge.EVENT_BUS.post(event);
        switch (event.getImpactResult()) {
            case SKIP_ENTITY -> {
                if (hit.getType() == HitResult.Type.ENTITY) cir.setReturnValue(ProjectileDeflection.NONE);
            }
            case STOP_AT_CURRENT -> universalcraft$stop = true;
            case STOP_AT_CURRENT_NO_DAMAGE -> {
                self.discard();
                cir.setReturnValue(ProjectileDeflection.NONE);
            }
            default -> { }
        }
    }

    @Inject(method = "hitTargetOrDeflectSelf", at = @At("RETURN"))
    private void universalcraft$stopAfter(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (universalcraft$stop) {
            universalcraft$stop = false;
            ((Projectile) (Object) this).discard();
        }
    }
}