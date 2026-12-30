package dev.universalcraft.neo.attach.mixin;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** NeoForge's attachments on every chunk; the stand-in for a finished chunk answers with that chunk's. */
@Mixin(ChunkAccess.class)
abstract class AttachChunkMixin implements IAttachmentHolder {
    @Unique
    private AttachmentHolder universalcraft$held;

    @Override
    public AttachmentHolder universalcraft$attachments() {
        if ((Object) this instanceof ImposterProtoChunk imposter) {
            return ((IAttachmentHolder) imposter.getWrapped()).universalcraft$attachments();
        }
        if (universalcraft$held == null) universalcraft$held = new AttachmentHolder.AsField(this);
        return universalcraft$held;
    }
}
