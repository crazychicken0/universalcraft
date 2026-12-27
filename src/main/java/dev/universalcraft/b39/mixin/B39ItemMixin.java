package dev.universalcraft.b39.mixin;

import dev.universalcraft.b39.Nameable;
import dev.universalcraft.b39.Unnamed;
import dev.universalcraft.forge.ForgeRegistration;
import dev.universalcraft.shim.OldItemNameBlockItem;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** An item built without an id (see Unnamed): its name and model are set when it is registered. 26.4 has its own copy. */
@Mixin(Item.class)
abstract class B39ItemMixin implements Nameable {
    @Shadow @Final @Mutable
    protected String descriptionId;
    @Shadow @Final @Mutable
    private DataComponentMap components;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static Item.Properties universalcraft$placeholder(Item.Properties properties) {
        if (((B39ItemPropertiesAccess) properties).universalcraft$id() == null && ForgeRegistration.current(Registries.ITEM) == null) {
            properties.setId(Unnamed.key(Registries.ITEM));
        }
        return properties;
    }

    @Override
    public void universalcraft$name(ResourceKey<?> key) {
        DataComponentMap.Builder fixed = DataComponentMap.builder().addAll(components);
        boolean changed = false;
        if (Unnamed.is(descriptionId)) {
            Object self = this;
            String kind = self instanceof BlockItem && !(self instanceof OldItemNameBlockItem) ? "block" : "item";
            descriptionId = kind + "." + key.location().getNamespace() + "." + key.location().getPath().replace('/', '.');
            fixed.set(DataComponents.ITEM_NAME, Component.translatable(descriptionId));
            changed = true;
        }
        if (Unnamed.is(components.get(DataComponents.ITEM_MODEL))) {
            fixed.set(DataComponents.ITEM_MODEL, key.location());
            changed = true;
        }
        if (changed) components = fixed.build();
    }
}
