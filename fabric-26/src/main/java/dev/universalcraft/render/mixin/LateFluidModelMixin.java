package dev.universalcraft.render.mixin;

import dev.universalcraft.render.RenderFluids;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mods' fluids draw with the textures they name after the reload; see {@link RenderFluids#late}. */
@Mixin(FluidStateModelSet.class)
abstract class LateFluidModelMixin {
    @Unique
    private final Map<Fluid, FluidModel> universalcraft$late = new ConcurrentHashMap<>();

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void universalcraft$textures(FluidState state, CallbackInfoReturnable<FluidModel> cir) {
        FluidModel model = RenderFluids.late(state.getType(), universalcraft$late);
        if (model != null) cir.setReturnValue(model);
    }
}