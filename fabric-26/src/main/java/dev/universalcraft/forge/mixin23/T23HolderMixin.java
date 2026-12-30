package dev.universalcraft.forge.mixin23;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * tinkers23 (26.4): a Forge ingredient holds item stacks and is read with the data packs, before 26.4 has bound the
 * items' components. Until then a stack gets what the item's Properties set.
 */
@Mixin(Holder.Reference.class)
public abstract class T23HolderMixin {
    @Shadow
    private DataComponentMap components;

    @Shadow
    public abstract Object value();

    @Shadow @Nullable
    private ReferenceSet<TagKey<?>> tags;

    @Inject(method = "components", at = @At("HEAD"), cancellable = true)
    private void universalcraft$unbound(CallbackInfoReturnable<DataComponentMap> cir) {
        if (components == null && value() instanceof Item item) cir.setReturnValue(item.components());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "is(Lnet/minecraft/tags/TagKey;)Z", at = @At("HEAD"), cancellable = true)
    private void universalcraft$unboundTag(TagKey<?> tag, CallbackInfoReturnable<Boolean> cir) {
        if (tags == null) {
            List<Holder<Object>> pending = dev.universalcraft.shim.T23PendingTags.members((TagKey) tag);
            cir.setReturnValue(pending != null && pending.contains(this));
        }
    }
}
