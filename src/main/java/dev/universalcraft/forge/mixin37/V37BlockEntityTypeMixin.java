package dev.universalcraft.forge.mixin37;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Old block entities of a mod that build on a game one (its sign, its furnace) pass the game's type to the constructor
 * and answer their own from getType(), which 1.20.1 was content with. The game now checks the constructor's type against
 * the block and throws; a block that getType()'s type takes is accepted.
 */
@Mixin(BlockEntity.class)
public abstract class V37BlockEntityTypeMixin {
    @Shadow
    @Final
    private BlockEntityType<?> type;

    @Shadow
    public abstract BlockEntityType<?> getType();

    @Inject(method = "isValidBlockState", at = @At("RETURN"), cancellable = true)
    private void v37$byOwnType(BlockState state, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ()) {
            BlockEntityType<?> own = getType();
            if (own != null && own != type && own.isValid(state)) {
                info.setReturnValue(true);
            }
        }
    }
}
