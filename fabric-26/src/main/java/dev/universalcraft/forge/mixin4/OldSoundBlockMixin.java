package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldSoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A block made with a mod's own sound type keeps it (26.4). */
@Mixin(BlockBehaviour.class)
abstract class OldSoundBlockMixin implements OldSoundType.Custom {
    @Unique
    private @Nullable OldSoundType universalcraft$oldSound;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$keep(BlockBehaviour.Properties properties, CallbackInfo ci) {
        universalcraft$oldSound = ((OldSoundType.Custom) properties).universalcraft$oldSound();
    }

    @Override
    public @Nullable OldSoundType universalcraft$oldSound() {
        return universalcraft$oldSound;
    }

    @Override
    public void universalcraft$setOldSound(@Nullable OldSoundType type) {
        universalcraft$oldSound = type;
    }
}