package dev.universalcraft.forge.mixin23;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

    @Inject(method = "components", at = @At("HEAD"), cancellable = true)
    private void universalcraft$unbound(CallbackInfoReturnable<DataComponentMap> cir) {
        if (components == null && value() instanceof Item item) cir.setReturnValue(item.components());
    }
}