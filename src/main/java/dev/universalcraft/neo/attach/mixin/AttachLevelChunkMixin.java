package dev.universalcraft.neo.attach.mixin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A generated or loaded chunk hands its attachments to the one that takes its place in the level. */
@Mixin(LevelChunk.class)
abstract class AttachLevelChunkMixin {
    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V", at = @At("TAIL"))
    private void universalcraft$takeAttachments(ServerLevel level, ProtoChunk from, LevelChunk.PostLoadProcessor postLoad, CallbackInfo ci) {
        ((IAttachmentHolder) this).universalcraft$attachments().universalcraft$moveFrom(((IAttachmentHolder) from).universalcraft$attachments());
    }
}
