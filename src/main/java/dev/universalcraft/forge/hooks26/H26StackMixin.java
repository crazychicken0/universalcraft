package dev.universalcraft.forge.hooks26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.BiConsumer;

/**
 * Forge's ItemStack.onItemUseFirst, and Forge's ItemStack.getAttributeModifiers: for an item whose class overrides
 * getAttributeModifiers (or 1.20.1's getDefaultAttributeModifiers) the item's modifiers stand in for its component's
 * (enchantment modifiers are added after them as the game does).
 */
@Mixin(ItemStack.class)
abstract class H26StackMixin implements H26Hooks.StackHooks {
    @Override
    public InteractionResult onItemUseFirst(UseOnContext context) {
        return H26Hooks.stackUseFirst((ItemStack) (Object) this, context);
    }

    @WrapOperation(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ItemAttributeModifiers;forEach(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"))
    private void universalcraft$forgeModifiers(ItemAttributeModifiers modifiers, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer, Operation<Void> original) {
        ItemStack self = (ItemStack) (Object) this;
        if (H26Hooks.forgeModifiers(self)) H26Hooks.eachModifier(self, slot, consumer);
        else original.call(modifiers, slot, consumer);
    }

    @WrapOperation(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ItemAttributeModifiers;forEach(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V"))
    private void universalcraft$forgeGroupModifiers(ItemAttributeModifiers modifiers, EquipmentSlotGroup group, TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer, Operation<Void> original) {
        ItemStack self = (ItemStack) (Object) this;
        if (H26Hooks.forgeModifiers(self)) H26Hooks.eachModifier(self, group, consumer);
        else original.call(modifiers, group, consumer);
    }
}
