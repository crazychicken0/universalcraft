package dev.universalcraft.render.mixin;

import dev.universalcraft.shim.LegacyShaderOverrides;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Old mod packs must not replace 26.4's core shaders. */
@Mixin(PackRepository.class)
abstract class LegacyShaderOverridesMixin {
    @Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
    private void universalcraft$filterLegacyShaders(CallbackInfoReturnable<List<PackResources>> ci) {
        List<PackResources> original = ci.getReturnValue();
        List<PackResources> wrapped = new ArrayList<>(original.size());
        for (PackResources resources : original) wrapped.add(LegacyShaderOverrides.wrapIfMod(resources));
        ci.setReturnValue(wrapped);
    }
}
