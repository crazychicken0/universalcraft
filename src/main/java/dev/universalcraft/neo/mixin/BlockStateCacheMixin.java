package dev.universalcraft.neo.mixin;

import dev.universalcraft.neo.NeoStateCaches;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateCacheMixin {
    @Inject(method = "initCache", at = @At("HEAD"), cancellable = true)
    private void universalcraft$later(CallbackInfo info) {
        if (NeoStateCaches.hold((BlockBehaviour.BlockStateBase) (Object) this)) info.cancel();
    }
}
