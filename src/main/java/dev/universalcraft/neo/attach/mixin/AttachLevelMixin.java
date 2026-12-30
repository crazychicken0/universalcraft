package dev.universalcraft.neo.attach.mixin;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** NeoForge's attachments on a level, for as long as it is loaded: they are not saved yet (NeoAttachments says so). */
@Mixin(Level.class)
abstract class AttachLevelMixin implements IAttachmentHolder {
    @Unique
    private AttachmentHolder universalcraft$held;

    @Override
    public AttachmentHolder universalcraft$attachments() {
        if (universalcraft$held == null) universalcraft$held = new AttachmentHolder.AsField(this);
        return universalcraft$held;
    }
}
