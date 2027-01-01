package dev.universalcraft.forge.mixin23;

import dev.universalcraft.shim.T26AdvancementRequirements;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old Forge mods still mutate Advancement.requirements as a String[][] field. */
@Mixin(Advancement.class)
public abstract class T23AdvancementMixin {
    @Shadow @Final
    private AdvancementRequirements requirements;

    @Unique
    public String[][] universalcraft$legacyRequirements;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$copyRequirements(CallbackInfo ci) {
        universalcraft$legacyRequirements = T26AdvancementRequirements.legacy(requirements);
    }

    /** Keeps the game's accessor in sync with mutations through the old field. */
    @Overwrite
    public AdvancementRequirements requirements() {
        return T26AdvancementRequirements.current(universalcraft$legacyRequirements);
    }
}
