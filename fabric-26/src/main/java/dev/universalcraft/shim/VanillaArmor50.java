package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Locale;

/** The vanilla armour materials with 1.20.1's numbers, for mods that build their own armour from them. */
public enum VanillaArmor50 implements OldArmorMaterial {
    LEATHER(5, 1, 2, 3, 1, 15, 0, 0),
    CHAIN(15, 1, 4, 5, 2, 12, 0, 0),
    IRON(15, 2, 5, 6, 2, 9, 0, 0),
    GOLD(7, 1, 3, 5, 2, 25, 0, 0),
    DIAMOND(33, 3, 6, 8, 3, 10, 2, 0),
    TURTLE(25, 2, 5, 6, 2, 9, 0, 0),
    NETHERITE(37, 3, 6, 8, 3, 15, 3, 0.1f);

    private final int durability;
    private final int boots;
    private final int legs;
    private final int chest;
    private final int helmet;
    private final int enchantment;
    private final float toughness;
    private final float knockback;

    VanillaArmor50(int durability, int boots, int legs, int chest, int helmet, int enchantment, float toughness, float knockback) {
        this.durability = durability;
        this.boots = boots;
        this.legs = legs;
        this.chest = chest;
        this.helmet = helmet;
        this.enchantment = enchantment;
        this.toughness = toughness;
        this.knockback = knockback;
    }

    @Override
    public int getDurabilityForType(OldArmorItem.Type type) {
        return durability * switch (type.getSlot()) {
            case HEAD -> 11;
            case CHEST -> 16;
            case LEGS -> 15;
            default -> 13;
        };
    }

    @Override
    public int getDefenseForType(OldArmorItem.Type type) {
        return switch (type.getSlot()) {
            case HEAD -> helmet;
            case CHEST -> chest;
            case LEGS -> legs;
            default -> boots;
        };
    }

    @Override
    public int getEnchantmentValue() {
        return enchantment;
    }

    @Override
    public SoundEvent getEquipSound() {
        return (switch (this) {
            case LEATHER -> SoundEvents.ARMOR_EQUIP_LEATHER;
            case CHAIN -> SoundEvents.ARMOR_EQUIP_CHAIN;
            case IRON -> SoundEvents.ARMOR_EQUIP_IRON;
            case GOLD -> SoundEvents.ARMOR_EQUIP_GOLD;
            case DIAMOND -> SoundEvents.ARMOR_EQUIP_DIAMOND;
            case TURTLE -> SoundEvents.ARMOR_EQUIP_TURTLE;
            case NETHERITE -> SoundEvents.ARMOR_EQUIP_NETHERITE;
        }).value();
    }

    @Override
    public Ingredient getRepairIngredient() {
        Item item = switch (this) {
            case LEATHER -> Items.LEATHER;
            case CHAIN, IRON -> Items.IRON_INGOT;
            case GOLD -> Items.GOLD_INGOT;
            case DIAMOND -> Items.DIAMOND;
            case TURTLE -> Items.TURTLE_SCUTE;
            case NETHERITE -> Items.NETHERITE_INGOT;
        };
        return Ingredient.of(item);
    }

    @Override
    public String getName() {
        return this == CHAIN ? "chainmail" : name().toLowerCase(Locale.ROOT);
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockback;
    }
}