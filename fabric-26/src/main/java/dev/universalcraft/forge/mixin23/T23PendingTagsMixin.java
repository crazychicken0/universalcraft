package dev.universalcraft.forge.mixin23;

import dev.universalcraft.shim.T23PendingTags;
import net.minecraft.core.MappedRegistry;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** tinkers23 (26.4): keeps the tags of a reload where Forge's conditions can read them. */
@Mixin(MappedRegistry.class)
public abstract class T23PendingTagsMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "prepareTagReload", at = @At("HEAD"))
    private void universalcraft$keep(TagLoader.LoadResult<?> tags, CallbackInfoReturnable<?> cir) {
        T23PendingTags.loading((net.minecraft.resources.ResourceKey) tags.key(), tags.tags());
    }

    @Inject(method = "prepareTagReload", at = @At("RETURN"))
    private void universalcraft$keepSets(TagLoader.LoadResult<?> tags, CallbackInfoReturnable<net.minecraft.core.Registry.PendingTags<?>> cir) {
        dev.universalcraft.shim.T24PendingSets.loading(cir.getReturnValue().key(), cir.getReturnValue().lookup());
    }
}