package dev.universalcraft.play38.mixin;

import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.DependantName;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Old mods give many items one Item.Properties. The game names an item from its properties only when the components are
 * made, long after construction, so every item took the name prefix the shared object was last given: block items were
 * called item.&lt;mod&gt;.&lt;id&gt;. The name and model are kept as they were when the item was constructed.
 */
@Mixin(Item.Properties.class)
public abstract class V38ItemNameMixin {
    @Shadow
    private DependantName<Item, String> descriptionId;

    @Shadow
    @Final
    private DependantName<Item, net.minecraft.resources.Identifier> model;

    @Inject(method = "finalizeInitializer", at = @At("RETURN"), cancellable = true)
    private void universalcraft$keepName(CallbackInfoReturnable<DataComponentInitializers.Initializer<Item>> cir) {
        DependantName<Item, String> name = descriptionId;
        DependantName<Item, net.minecraft.resources.Identifier> shown = model;
        cir.setReturnValue(cir.getReturnValue().andThen((builder, provider, key) -> {
            builder.set(DataComponents.ITEM_NAME, Component.translatable(name.get(key)));
            builder.set(DataComponents.ITEM_MODEL, shown.get(key));
        }));
    }
}
