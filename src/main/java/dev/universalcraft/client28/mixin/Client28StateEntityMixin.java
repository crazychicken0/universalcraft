package dev.universalcraft.client28.mixin;

import dev.universalcraft.shim.ClientRenderStates;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records in each state the game makes for an entity which entity and partial tick it was made from (see
 * {@link ClientRenderStates}). createRenderState(entity, partialTick) makes a fresh state and extracts it; the entity is
 * recorded once extraction is done.
 */
@Mixin(EntityRenderer.class)
public abstract class Client28StateEntityMixin {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private void universalcraft$recordEntity(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> info) {
        if (info.getReturnValue() instanceof ClientRenderStates.Holder h) h.universalcraft$extractedFrom(entity, partialTick);
    }
}
