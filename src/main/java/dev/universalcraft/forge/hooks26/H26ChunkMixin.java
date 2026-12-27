package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's BlockEntity.onLoad: right after a block entity is added to a chunk that is in the level, and for the block
 * entities a chunk loads with, at the level's next block entity tick (H26LevelMixin), as Forge's LevelChunk did.
 */
@Mixin(LevelChunk.class)
abstract class H26ChunkMixin {
    @Inject(method = "addAndRegisterBlockEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;updateBlockEntityTicker(Lnet/minecraft/world/level/block/entity/BlockEntity;)V", shift = At.Shift.AFTER))
    private void universalcraft$onLoad(BlockEntity blockEntity, CallbackInfo ci) {
        H26Hooks.onLoad(blockEntity);
    }

    @Inject(method = "registerAllBlockEntitiesAfterLevelLoad", at = @At("HEAD"))
    private void universalcraft$freshBlockEntities(CallbackInfo ci) {
        LevelChunk self = (LevelChunk) (Object) this;
        ((H26Hooks.FreshBlockEntities) self.getLevel()).universalcraft$addFresh(self.getBlockEntities().values());
    }
}
