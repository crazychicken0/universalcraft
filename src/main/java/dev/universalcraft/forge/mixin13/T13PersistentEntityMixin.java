package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13Persistent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * tinkers13: Forge's per-entity persistent data (IForgeEntity.getPersistentData): a tag made when first asked for,
 * saved as a copy under "ForgeData" with the entity and read back from there when the entity loads, as Forge did.
 */
@Mixin(Entity.class)
abstract class T13PersistentEntityMixin implements T13Persistent {
    @Unique
    private @Nullable CompoundTag universalcraft$persistentData;

    @Override
    public CompoundTag getPersistentData() {
        if (universalcraft$persistentData == null) universalcraft$persistentData = new CompoundTag();
        return universalcraft$persistentData;
    }

    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void universalcraft$savePersistentData(ValueOutput output, CallbackInfo ci) {
        if (universalcraft$persistentData != null) output.store("ForgeData", CompoundTag.CODEC, universalcraft$persistentData.copy());
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void universalcraft$loadPersistentData(ValueInput input, CallbackInfo ci) {
        input.read("ForgeData", CompoundTag.CODEC).ifPresent(tag -> universalcraft$persistentData = tag);
    }
}
