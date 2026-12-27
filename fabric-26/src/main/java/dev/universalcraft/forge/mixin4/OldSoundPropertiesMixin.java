package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldSoundType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A mod's own sound type on block properties (26.4); a later sound or noSound replaces it, and copies keep it. */
@Mixin(BlockBehaviour.Properties.class)
abstract class OldSoundPropertiesMixin implements OldSoundType.Custom {
    @Unique
    private @Nullable OldSoundType universalcraft$oldSound;

    @Override
    public @Nullable OldSoundType universalcraft$oldSound() {
        return universalcraft$oldSound;
    }

    @Override
    public void universalcraft$setOldSound(@Nullable OldSoundType type) {
        universalcraft$oldSound = type;
    }

    @Inject(method = "sound", at = @At("HEAD"))
    private void universalcraft$replace(ResourceKey<BlockSoundSet> key, CallbackInfoReturnable<BlockBehaviour.Properties> cir) {
        universalcraft$oldSound = null;
    }

    @Inject(method = "noSound", at = @At("HEAD"))
    private void universalcraft$silence(CallbackInfoReturnable<BlockBehaviour.Properties> cir) {
        universalcraft$oldSound = null;
    }

    @Inject(method = {"ofFullCopy", "ofLegacyCopy"}, at = @At("RETURN"))
    private static void universalcraft$copy(BlockBehaviour block, CallbackInfoReturnable<BlockBehaviour.Properties> cir) {
        ((OldSoundType.Custom) cir.getReturnValue()).universalcraft$setOldSound(((OldSoundType.Custom) block).universalcraft$oldSound());
    }
}