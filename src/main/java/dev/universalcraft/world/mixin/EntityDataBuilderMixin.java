package dev.universalcraft.world.mixin;

import dev.universalcraft.shim.WorldSaves;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entities of 1.20.1 defined their data without being given a builder; keeps the one in use. */
@Mixin(SynchedEntityData.Builder.class)
abstract class EntityDataBuilderMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$begin(SyncedDataHolder holder, CallbackInfo info) { WorldSaves.defining((SynchedEntityData.Builder) (Object) this); }

    @Inject(method = "build", at = @At("HEAD"))
    private void universalcraft$end(CallbackInfoReturnable<SynchedEntityData> info) { WorldSaves.defined((SynchedEntityData.Builder) (Object) this); }
}
