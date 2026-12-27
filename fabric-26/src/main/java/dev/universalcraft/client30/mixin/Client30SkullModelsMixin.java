package dev.universalcraft.client30.mixin;

import dev.universalcraft.shim.Client30Skulls;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.level.block.SkullBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A skull type the game has no model for (a mod's) gets the model a Forge mod registered for it through
 * CreateSkullModels with the same model set (Client30Skulls). The game makes every skull model here: for skull blocks,
 * heads worn by entities and head items.
 */
@Mixin(SkullBlockRenderer.class)
abstract class Client30SkullModelsMixin {
    @Inject(method = "createModel", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$modModel(EntityModelSet models, SkullBlock.Type type, CallbackInfoReturnable<SkullModelBase> cir) {
        if (cir.getReturnValue() == null) {
            SkullModelBase model = Client30Skulls.modModel(models, type);
            if (model != null) cir.setReturnValue(model);
        }
    }
}
