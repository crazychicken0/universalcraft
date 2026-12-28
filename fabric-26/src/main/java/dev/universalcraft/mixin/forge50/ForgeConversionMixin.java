package dev.universalcraft.mixin.forge50;

import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's LivingConversionEvent: a mob about to become another, and the one it became. */
@Mixin(Mob.class)
public class ForgeConversionMixin {
    private static final String CONVERT = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;"
            + "Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;";

    @Inject(method = CONVERT, at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked")
    private <T extends Mob> void uc$converting(EntityType<T> type, ConversionParams params, EntitySpawnReason reason,
                                               ConversionParams.AfterConversion<T> after, CallbackInfoReturnable<T> cir) {
        Mob mob = (Mob) (Object) this;
        if (!mob.level().isClientSide() && MinecraftForge.EVENT_BUS.post(new LivingConversionEvent.Pre(mob, (EntityType<Mob>) type))) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = CONVERT, at = @At("RETURN"))
    private <T extends Mob> void uc$converted(EntityType<T> type, ConversionParams params, EntitySpawnReason reason,
                                              ConversionParams.AfterConversion<T> after, CallbackInfoReturnable<T> cir) {
        T became = cir.getReturnValue();
        if (became != null) MinecraftForge.EVENT_BUS.post(new LivingConversionEvent.Post((Mob) (Object) this, became));
    }
}