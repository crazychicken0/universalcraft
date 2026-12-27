package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives items of converted Forge mods the id they are being registered under. Old mods often share one Properties. */
@Mixin(Item.Properties.class)
abstract class ItemPropertiesMixin {
    @Shadow
    private ResourceKey<Item> id;

    @Shadow
    public abstract Item.Properties useBlockDescriptionPrefix();

    @Shadow
    public abstract Item.Properties useItemDescriptionPrefix();

    @Inject(method = "effectiveModel", at = @At("HEAD"))
    private void universalcraft$useRegisteredId(CallbackInfoReturnable<ResourceLocation> info) {
        ResourceKey<Item> current = ForgeRegistration.current(Registries.ITEM);
        if (current != null) id = current;
    }

    @Inject(method = "effectiveDescriptionId", at = @At("HEAD"))
    private void universalcraft$useRegisteredName(CallbackInfoReturnable<String> info) {
        ResourceKey<Item> current = ForgeRegistration.current(Registries.ITEM);
        if (current == null) return;
        id = current;
        if (ForgeRegistration.takeBlockItem()) useBlockDescriptionPrefix();
        else useItemDescriptionPrefix();
    }
}
