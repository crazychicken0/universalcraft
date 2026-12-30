package dev.universalcraft.neo.attach.mixin;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A respawning player is a new entity: what is to outlive a death, or everything after the End, goes along. */
@Mixin(ServerPlayer.class)
abstract class AttachPlayerMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void universalcraft$copyAttachments(ServerPlayer old, boolean keepEverything, CallbackInfo ci) {
        ((IAttachmentHolder) this).universalcraft$attachments().universalcraft$copyFrom(
                ((IAttachmentHolder) old).universalcraft$attachments(), old.registryAccess(), !keepEverything);
    }
}
