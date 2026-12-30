package dev.universalcraft.neo.attach.mixin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's attachments on every entity, saved under NeoForge's own key and read back before the entity's own data. */
@Mixin(Entity.class)
abstract class AttachEntityMixin implements IAttachmentHolder {
    @Unique
    private AttachmentHolder universalcraft$held;

    @Override
    public AttachmentHolder universalcraft$attachments() {
        if (universalcraft$held == null) universalcraft$held = new AttachmentHolder.AsField(this);
        return universalcraft$held;
    }

    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void universalcraft$saveAttachments(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$held == null) return;
        CompoundTag tag = universalcraft$held.serializeAttachments(((Entity) (Object) this).registryAccess());
        if (tag != null) output.store(AttachmentHolder.ATTACHMENTS_NBT_KEY, CompoundTag.CODEC, tag);
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void universalcraft$loadAttachments(ValueInput input, CallbackInfo ci) {
        input.read(AttachmentHolder.ATTACHMENTS_NBT_KEY, CompoundTag.CODEC).ifPresent(universalcraft$attachments()::universalcraft$load);
    }
}
