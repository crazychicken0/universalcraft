package dev.universalcraft.b39.mixin;

import dev.universalcraft.b39.Nameable;
import dev.universalcraft.b39.Unnamed;
import dev.universalcraft.forge.ForgeRegistration;
import dev.universalcraft.shim.OldItemNameBlockItem;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * An item built without an id (see Unnamed). 26.4 builds an item's components later, from the key they are filed under,
 * so what the constructor would file is held back and filed when the item is registered.
 */
@Mixin(Item.class)
abstract class B39ItemMixin implements Nameable {
    @Shadow @Final @Mutable
    protected String descriptionId;
    @Unique
    private DataComponentInitializers.Initializer<Item> universalcraft$held;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static Item.Properties universalcraft$placeholder(Item.Properties properties) {
        if (((B39ItemPropertiesAccess) properties).universalcraft$id() == null && ForgeRegistration.current(Registries.ITEM) == null) {
            properties.setId(Unnamed.key(Registries.ITEM));
        }
        return properties;
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/component/DataComponentInitializers;add(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/component/DataComponentInitializers$Initializer;)V"))
    private void universalcraft$hold(DataComponentInitializers all, ResourceKey<Item> key, DataComponentInitializers.Initializer<Item> initializer) {
        if (Unnamed.is(key)) universalcraft$held = initializer;
        else all.add(key, initializer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void universalcraft$name(ResourceKey<?> key) {
        if (universalcraft$held == null) return;
        DataComponentInitializers.Initializer<Item> initializer = universalcraft$held;
        if (Unnamed.is(descriptionId)) { // not one the mod chose itself
            Object self = this;
            String kind = self instanceof BlockItem && !(self instanceof OldItemNameBlockItem) ? "block" : "item";
            String name = kind + "." + key.identifier().getNamespace() + "." + key.identifier().getPath().replace('/', '.');
            descriptionId = name;
            initializer = initializer.andThen((components, provider, id) -> components.set(DataComponents.ITEM_NAME, Component.translatable(name)));
        }
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add((ResourceKey<Item>) key, initializer);
        universalcraft$held = null;
    }
}
