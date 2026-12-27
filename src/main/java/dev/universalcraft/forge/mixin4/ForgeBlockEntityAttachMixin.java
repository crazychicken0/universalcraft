package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeAttachedCaps;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's AttachCapabilitiesEvent&lt;BlockEntity&gt;, posted at the end of the constructor; the attached capabilities
 * are saved and loaded under "ForgeCaps" and invalidated with the block entity. BlockEntityCapsMixin asks them after
 * the game's own containers, as Forge's block entities called super last.
 */
@Mixin(BlockEntity.class)
abstract class ForgeBlockEntityAttachMixin implements ForgeAttachedCaps.Holder {
    @Unique
    private @Nullable ForgeAttachedCaps universalcraft$attached;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$gatherCapabilities(BlockEntityType<?> type, BlockPos pos, BlockState state, CallbackInfo ci) {
        universalcraft$attached = ForgeAttachedCaps.gather(BlockEntity.class, (BlockEntity) (Object) this);
    }

    @Override
    public @Nullable ForgeAttachedCaps universalcraft$attached() {
        return universalcraft$attached;
    }

    @Inject(method = "saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V", at = @At("TAIL"))
    private void universalcraft$saveCaps(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$attached != null && universalcraft$attached.saves()) output.store("ForgeCaps", CompoundTag.CODEC, universalcraft$attached.serialize());
    }

    @Inject(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("HEAD"))
    private void universalcraft$loadCaps(ValueInput input, CallbackInfo ci) {
        if (universalcraft$attached != null) input.read("ForgeCaps", CompoundTag.CODEC).ifPresent(universalcraft$attached::deserialize);
    }

    @Inject(method = "setRemoved", at = @At("TAIL"))
    private void universalcraft$invalidate(CallbackInfo ci) {
        if (universalcraft$attached != null) universalcraft$attached.invalidate();
    }
}