package dev.universalcraft.forge.mixin4;

import dev.universalcraft.shim.OldSoundType;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** The sounds of a block made with a mod's own sound type (26.4): that type, as a set of its own. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class OldSoundStateMixin {
    @Inject(method = "getSoundsAsHolder", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldSounds(LevelReader level, CallbackInfoReturnable<Optional<Holder<BlockSoundSet>>> cir) {
        OldSoundType old = ((OldSoundType.Custom) ((BlockBehaviour.BlockStateBase) (Object) this).getBlock()).universalcraft$oldSound();
        if (old != null) cir.setReturnValue(Optional.of(Holder.direct(old.asSet())));
    }
}