package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13Persistent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * tinkers13: Forge's per-block-entity persistent data (IForgeBlockEntity.getPersistentData), saved as a copy under
 * "ForgeData" wherever the block entity's own data is saved (with or without metadata, and for items) and read back
 * wherever it is loaded, where ForgeBlockEntityAttachMixin keeps "ForgeCaps".
 */
@Mixin(BlockEntity.class)
abstract class T13PersistentBlockEntityMixin implements T13Persistent {
    @Unique
    private @Nullable CompoundTag universalcraft$persistentData;

    @Override
    public CompoundTag getPersistentData() {
        if (universalcraft$persistentData == null) universalcraft$persistentData = new CompoundTag();
        return universalcraft$persistentData;
    }

    @Inject(method = {"saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V",
            "saveCustomOnly(Lnet/minecraft/world/level/storage/ValueOutput;)V"}, at = @At("TAIL"))
    private void universalcraft$savePersistentData(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$persistentData != null) output.store("ForgeData", CompoundTag.CODEC, universalcraft$persistentData.copy());
    }

    @Inject(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("HEAD"))
    private void universalcraft$loadPersistentData(ValueInput input, CallbackInfo ci) {
        input.read("ForgeData", CompoundTag.CODEC).ifPresent(tag -> universalcraft$persistentData = tag);
    }
}
