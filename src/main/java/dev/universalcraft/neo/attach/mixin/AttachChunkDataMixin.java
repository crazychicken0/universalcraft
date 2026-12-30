package dev.universalcraft.neo.attach.mixin;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.neo.NeoAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Takes a chunk's attachments along to the disk and back. */
@Mixin(SerializableChunkData.class)
abstract class AttachChunkDataMixin implements NeoAttachments.ChunkData {
    @Unique
    private CompoundTag universalcraft$tag;

    @Override
    public CompoundTag universalcraft$attachmentTag() {
        return universalcraft$tag;
    }

    @Override
    public void universalcraft$attachmentTag(CompoundTag tag) {
        universalcraft$tag = tag;
    }

    @Inject(method = "copyOf", at = @At("RETURN"))
    private static void universalcraft$copyAttachments(ServerLevel level, ChunkAccess chunk, CallbackInfoReturnable<SerializableChunkData> cir) {
        CompoundTag tag = ((IAttachmentHolder) chunk).universalcraft$attachments().serializeAttachments(level.registryAccess());
        ((NeoAttachments.ChunkData) (Object) cir.getReturnValue()).universalcraft$attachmentTag(tag);
    }

    @Inject(method = "write", at = @At("RETURN"))
    private void universalcraft$writeAttachments(CallbackInfoReturnable<CompoundTag> cir) {
        if (universalcraft$tag != null) cir.getReturnValue().put(AttachmentHolder.ATTACHMENTS_NBT_KEY, universalcraft$tag);
    }

    @Inject(method = "parse", at = @At("RETURN"))
    private static void universalcraft$parseAttachments(CallbackInfoReturnable<SerializableChunkData> cir, @Local(argsOnly = true) CompoundTag tag) {
        if (cir.getReturnValue() == null) return;
        tag.getCompound(AttachmentHolder.ATTACHMENTS_NBT_KEY).ifPresent(((NeoAttachments.ChunkData) (Object) cir.getReturnValue())::universalcraft$attachmentTag);
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void universalcraft$readAttachments(CallbackInfoReturnable<ProtoChunk> cir) {
        if (universalcraft$tag != null) ((IAttachmentHolder) cir.getReturnValue()).universalcraft$attachments().universalcraft$load(universalcraft$tag);
    }
}
