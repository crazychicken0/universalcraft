package dev.universalcraft.neo.attach.mixin;
import dev.universalcraft.neo.NeoAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's attachments on every block entity, saved wherever its own data is. */
@Mixin(BlockEntity.class)
abstract class AttachBlockEntityMixin implements IAttachmentHolder {
    @Unique
    private AttachmentHolder universalcraft$held;

    @Override
    public AttachmentHolder universalcraft$attachments() {
        if (universalcraft$held == null) universalcraft$held = new AttachmentHolder.AsField(this);
        return universalcraft$held;
    }

    @Inject(method = {"saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V",
            "saveCustomOnly(Lnet/minecraft/world/level/storage/ValueOutput;)V"}, at = @At("TAIL"))
    private void universalcraft$saveAttachments(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$held == null) return;
        CompoundTag tag = universalcraft$held.serializeAttachments(NeoAttachments.registries(this));
        if (tag != null) output.store(AttachmentHolder.ATTACHMENTS_NBT_KEY, CompoundTag.CODEC, tag);
    }

    @Inject(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("HEAD"))
    private void universalcraft$loadAttachments(ValueInput input, CallbackInfo ci) {
        input.read(AttachmentHolder.ATTACHMENTS_NBT_KEY, CompoundTag.CODEC).ifPresent(universalcraft$attachments()::universalcraft$load);
    }
}
