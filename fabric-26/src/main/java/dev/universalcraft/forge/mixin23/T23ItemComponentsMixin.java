package dev.universalcraft.forge.mixin23;

import dev.universalcraft.shim.T23EarlyComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * tinkers23 (26.4): older mods read an item's food, durability or stack size in its constructor. 26.4 binds the
 * components only later, so until then the ones set on its Properties answer.
 */
@Mixin(Item.class)
public abstract class T23ItemComponentsMixin {
    @Unique
    private DataComponentMap.Builder universalcraft$early;

    @Shadow
    public abstract net.minecraft.core.Holder.Reference<Item> builtInRegistryHolder();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void universalcraft$keep(Item.Properties properties, CallbackInfo ci) {
        universalcraft$early = ((T23EarlyComponents) properties).universalcraft$own();
    }

    @Inject(method = "components", at = @At("HEAD"), cancellable = true)
    private void universalcraft$unbound(CallbackInfoReturnable<DataComponentMap> cir) {
        if (universalcraft$early == null || builtInRegistryHolder().areComponentsBound()) return;
        cir.setReturnValue(DataComponentMap.builder().addAll(DataComponents.COMMON_ITEM_COMPONENTS)
                .addAll(universalcraft$early.build()).build());
    }
}