package dev.universalcraft.visual37.mixin;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Until 26.x every entity had an id from its construction; now one only gets it when it joins a level, and asking before
 * throws. A mod's entity that is made to be drawn and never joins (Tinkers' tinker station draws an armor stand) gets a
 * negative id of its own when first asked, on the client only, where ids from the server replace any such one.
 */
@Mixin(Entity.class)
public abstract class V37EntityIdMixin {
    private static final AtomicInteger V37_NEXT = new AtomicInteger(-1_000_000);

    @Shadow
    private int id;

    @Shadow
    public abstract Level level();

    @Inject(method = "getId", at = @At("HEAD"))
    private void v37$assignForDrawing(CallbackInfoReturnable<Integer> info) {
        if (id == 0 && level() != null && level().isClientSide()) {
            id = V37_NEXT.getAndDecrement();
        }
    }
}
