package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

/**
 * What the stand-ins for TieredItem and ArmorItem share: 1.20.1 items took durability, enchantability and repair
 * material from their tier or armour material; the game now keeps those as data components, set up here, while
 * mixins (OldItemAnswersMixin) still ask the items' old methods where 1.20.1 asked them, so overrides keep working.
 */
public final class OldItemParts {
    private OldItemParts() { }

    /** Item.Properties, with whether durability was set (OldItemPropertiesMixin). */
    public interface PropertiesAccess {
        boolean universalcraft$hasDurability();

        void universalcraft$setDurability();
    }

    /**
     * Properties.durability of 1.20.1: a value of 0 or less made an item that never wears out, stacking to 1 until a
     * later stacksTo said otherwise. The game refuses a damage component on such a stack, so none is set.
     */
    public static Item.Properties durability(Item.Properties properties, int durability) {
        ((PropertiesAccess) properties).universalcraft$setDurability();
        return durability > 0 ? properties.durability(durability) : properties.stacksTo(1);
    }

    /** Implemented by the stand-ins: their old answers about enchanting and repairing. */
    public interface Answers {
        /** Item.isEnchantable(ItemStack) of 1.20.1. */
        boolean universalcraft$isEnchantable(ItemStack stack);

        /** Item.getEnchantmentValue() of 1.20.1. */
        int universalcraft$enchantmentValue();

        /** Item.isValidRepairItem(ItemStack, ItemStack) of 1.20.1. */
        boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair);
    }

    /**
     * Properties.defaultDurability of 1.20.1: durability, unless some was set already. A durability of 0 there meant
     * an undamageable item that stacks to 1; the game no longer accepts 0, so that is what it gets instead.
     */
    public static Item.Properties defaultDurability(Item.Properties properties, int durability) {
        if (((PropertiesAccess) properties).universalcraft$hasDurability()) return properties;
        return durability > 0 ? properties.durability(durability) : properties.stacksTo(1);
    }

    /** The enchantability component, which the game only takes when positive (0 meant not enchantable). */
    public static Item.Properties enchantable(Item.Properties properties, int value) {
        return value > 0 ? properties.enchantable(value) : properties;
    }

    /** Item.isEnchantable(ItemStack) of 1.20.1: stacks to one and can be worn out. */
    public static boolean oldIsEnchantable(Item item) {
        return item.getDefaultMaxStackSize() == 1 && item.components().getOrDefault(DataComponents.MAX_DAMAGE, 0) > 0;
    }

    /**
     * Whether an item that is not one of the stand-ins is armour in 1.20.1's sense (an ArmorItem): it is worn in a
     * humanoid armour slot and gives armour there. That excludes elytra, carved pumpkins and heads, as 1.20.1 did.
     */
    public static boolean isArmor(Item item) {
        Equippable e = item.components().get(DataComponents.EQUIPPABLE);
        if (e == null || e.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return false;
        ItemAttributeModifiers modifiers = item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().equals(Attributes.ARMOR) && entry.slot().test(e.slot())) return true;
        }
        return false;
    }

    /** Item.canBeDepleted, which mods override; the override is kept alive by an adapt rule and asked here. */
    public static boolean canBeDepleted(Item item) {
        return ((dev.universalcraft.forge.ForgeItemHooks.ItemAccess) item).canBeDepleted();
    }

    /**
     * The 1.20.1 ItemStack.hurtAndBreak(int, LivingEntity, Consumer), as Forge patched it: the item's damageItem is
     * asked first, then what is left is applied by the game.
     */
    public static void hurtAndBreak(ItemStack stack, int amount, net.minecraft.world.entity.LivingEntity holder,
                                    java.util.function.Consumer<net.minecraft.world.entity.LivingEntity> onBreak) {
        if (!(holder.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        net.minecraft.server.level.ServerPlayer player = holder instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
        if (player != null && player.hasInfiniteMaterials()) return;
        int left = dev.universalcraft.forge.ForgeItemHooks.damageItem(stack, amount, holder, onBreak);
        stack.hurtAndBreak(left, level, player, item -> onBreak.accept(holder));
    }
}
