package dev.universalcraft.forge.hooks26;

import com.google.common.collect.Multimap;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.ItemTags;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's item hooks with Forge's default answers (hooks26); converted mods' items override them. Also 1.20.1's
 * getDescriptionId(ItemStack), whose overrides name the stack: the game's getName(ItemStack) asks it when overridden.
 */
@Mixin(Item.class)
abstract class H26ItemMixin implements H26Hooks.ItemHooks {
    private Item universalcraft$self() {
        return (Item) (Object) this;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return H26Hooks.defaultRepairable(stack);
    }

    @Override
    public @Nullable EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return null;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return InteractionResult.PASS;
    }

    /** Forge: the enchantment's category accepts the item; here the enchantment's primary items. */
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.isPrimaryItem(stack);
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return true;
    }

    @Override
    public boolean isEnderMask(ItemStack stack, Player player, EnderMan enderman) {
        return stack.getItem() == Blocks.CARVED_PUMPKIN.asItem();
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return stack.getItem() == Items.LEATHER_BOOTS;
    }

    /** Forge: golden armor; the game names its piglin-safe armor by a tag. */
    @Override
    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return stack.is(ItemTags.PIGLIN_SAFE_ARMOR);
    }

    @Override
    public @Nullable String getCreatorModId(ItemStack stack) {
        return H26Hooks.defaultCreatorModId(stack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return universalcraft$getDefaultAttributeModifiers(slot);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> universalcraft$getDefaultAttributeModifiers(EquipmentSlot slot) {
        return H26Hooks.defaultModifiers(universalcraft$self(), slot);
    }

    @Override
    public String universalcraft$getDescriptionId(ItemStack stack) {
        return universalcraft$self().getDescriptionId();
    }

    @Override
    public String universalcraft$getDescriptionId() {
        return universalcraft$self().getDescriptionId();
    }

    @Inject(method = "getName(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/network/chat/Component;", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldDescriptionId(ItemStack stack, CallbackInfoReturnable<Component> cir) {
        String id = H26Hooks.descriptionId(universalcraft$self(), stack);
        if (id != null) cir.setReturnValue(Component.translatable(id));
    }
}
