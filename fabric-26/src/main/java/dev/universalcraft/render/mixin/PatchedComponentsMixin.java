package dev.universalcraft.render.mixin;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's PatchedDataComponentMap.isPatchEmpty, which its FluidStack asks. */
@Mixin(PatchedDataComponentMap.class)
abstract class PatchedComponentsMixin {
    @Shadow
    public abstract DataComponentPatch asPatch();

    public boolean isPatchEmpty() {
        return asPatch().isEmpty();
    }
}
