package dev.universalcraft.forge.mixin7;

import dev.universalcraft.forge.ForgeEntityTypeExt;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BiFunction;

/** EntityType.Builder.setCustomClientFactory keeps the factory here; the type built gets it, as in Forge. */
@Mixin(EntityType.Builder.class)
abstract class T7EntityTypeBuilderMixin implements ForgeEntityTypeExt {
    @Unique private BiFunction<?, ?, ?> universalcraft$clientFactory;

    @Override
    public BiFunction<?, ?, ?> universalcraft$clientFactory() {
        return universalcraft$clientFactory;
    }

    @Override
    public void universalcraft$setClientFactory(BiFunction<?, ?, ?> factory) {
        universalcraft$clientFactory = factory;
    }

    @Inject(method = "build", at = @At("RETURN"))
    private void universalcraft$giveClientFactory(ResourceKey<EntityType<?>> key, CallbackInfoReturnable<EntityType<?>> cir) {
        if (universalcraft$clientFactory != null) ((ForgeEntityTypeExt) cir.getReturnValue()).universalcraft$setClientFactory(universalcraft$clientFactory);
    }
}