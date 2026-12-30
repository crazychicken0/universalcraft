package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.EquipDispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Stands in for ArmorItem, removed in 1.21.4: armour is now an item with components. As in 1.20.1 the material gives
 * the item its durability for the piece (unless the properties have one), its armour, toughness and knockback
 * resistance in the piece's slot (knockback resistance only when positive, as Forge did), its enchantability, its
 * equip sound and its repair material; the item is worn in the piece's slot, swapped on use and put on by dispensers,
 * as Equippable does. The copy for 26.4, where the members keep the names they had in 1.20.1.
 *
 * <p>Not covered: how it looks when worn. 1.20.1 drew armour from the material's name; the game now draws an
 * equipment asset, which old mods do not have (Forge mods draw their own through client hooks).
 */
public class OldArmorItem extends Item implements OldItemParts.Answers {
    /** ArmorItem.DISPENSE_ITEM_BEHAVIOR: the stack goes onto someone in front of the dispenser who has room for it, or is thrown. */
    public static final T11DispenseItemBehavior DISPENSE_ITEM_BEHAVIOR = (source, stack) -> {
        var front = source.pos().relative(source.state().getValue(net.minecraft.world.level.block.DispenserBlock.FACING));
        for (var entity : source.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(front))) {
            var slot = entity.getEquipmentSlotForItem(stack);
            if (entity.isAlive() && entity.getItemBySlot(slot).isEmpty() && entity.isEquippableInSlot(stack, slot)) {
                entity.setItemSlot(slot, stack.split(1));
                return stack;
            }
        }
        return new T11DefaultDispense().dispense(source, stack);
    };
    /** ArmorItem.Type, with the slot and name of each piece. */
    public enum Type {
        HELMET(EquipmentSlot.HEAD, "helmet", ArmorType.HELMET),
        CHESTPLATE(EquipmentSlot.CHEST, "chestplate", ArmorType.CHESTPLATE),
        LEGGINGS(EquipmentSlot.LEGS, "leggings", ArmorType.LEGGINGS),
        BOOTS(EquipmentSlot.FEET, "boots", ArmorType.BOOTS);

        /** Compatibility field used by newer code; BODY is not an old enum value, so preserve legacy ordinals. */
        public static final Type BODY = BOOTS;

        private final EquipmentSlot slot;
        private final String name;
        private final ArmorType now;

        Type(EquipmentSlot slot, String name, ArmorType now) {
            this.slot = slot;
            this.name = name;
            this.now = now;
        }
        public EquipmentSlot getSlot() { return slot; }
        public String getName() { return name; }

        public int getDurability(int factor) {
            return factor * (this == HELMET ? 11 : this == CHESTPLATE ? 16 : this == LEGGINGS ? 15 : 13);
        }

        /** The game's ArmorType for this piece. */
        public ArmorType armorType() { return now; }
    }

    protected final Type type;
    private final int defense;
    private final float toughness;
    protected final float knockbackResistance;
    protected final OldArmorMaterial material;

    public OldArmorItem(OldArmorMaterial material, Type type, Item.Properties properties) {
        super(properties(material, type, properties));
        this.material = material;
        this.type = type;
        this.defense = material.getDefenseForType(type);
        this.toughness = material.getToughness();
        this.knockbackResistance = material.getKnockbackResistance();
    }

    /** ArmorItem as 1.21.1 had it, with a registry entry for its material. */
    public OldArmorItem(net.minecraft.core.Holder<NeoArmorMaterial> material, Type type, Item.Properties properties) {
        this(material.value().old(), type, properties);
    }

    private static Item.Properties properties(OldArmorMaterial material, Type type, Item.Properties properties) {
        properties = OldItemParts.defaultDurability(properties, material.getDurabilityForType(type));
        properties = OldItemParts.enchantable(properties, material.getEnchantmentValue());
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(type.getSlot());
        // The ids the game gives armour modifiers per piece, so that two pieces for one slot replace each other.
        Identifier id = Identifier.withDefaultNamespace("armor." + type.armorType().getName());
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, material.getDefenseForType(type), AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, material.getToughness(), AttributeModifier.Operation.ADD_VALUE), group);
        if (material.getKnockbackResistance() > 0) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, material.getKnockbackResistance(), AttributeModifier.Operation.ADD_VALUE), group);
        }
        Equippable.Builder equip = Equippable.builder(type.getSlot());
        SoundEvent sound = material.getEquipSound();
        if (sound != null) equip.setEquipSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound));
        return properties.attributes(modifiers.build()).component(DataComponents.EQUIPPABLE, equip.build());
    }

    /** dispenseArmor: puts the stack on a living entity in front of the dispenser, if one can wear it. */
    public static boolean dispenseArmor(BlockSource source, ItemStack stack) {
        return EquipDispenseBehavior.INSTANCE.execute(source, stack) instanceof DispenseBehavior.DispenseResult.Success;
    }
    public Type getType() { return type; }
    public OldArmorMaterial getMaterial() { return material; }
    public int getDefense() { return defense; }
    public float getToughness() { return toughness; }
    public EquipmentSlot getEquipmentSlot() { return type.getSlot(); }
    public SoundEvent getEquipSound() { return material.getEquipSound(); }
    public int getEnchantmentValue() { return material.getEnchantmentValue(); }
    /** isEnchantable(ItemStack), Item's answer */
    public boolean isEnchantable(ItemStack stack) { return OldItemParts.oldIsEnchantable(this); }
    /** isValidRepairItem: the material's repair material (Item's own answer was no). */
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) { return material.getRepairIngredient().test(repair); }

    @Override public boolean universalcraft$isEnchantable(ItemStack stack) { return isEnchantable(stack); }
    @Override public int universalcraft$enchantmentValue() { return getEnchantmentValue(); }
    @Override public boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair) { return isValidRepairItem(stack, repair); }

    /** As {@link #isArmor}, in a method that then casts to the stand-in: only a stand-in passes. */
    public static boolean isArmorWithCast(Object o) {
        return o instanceof OldArmorItem;
    }

    /** For an instanceof ArmorItem in an old mod: a stand-in, or armour of the game or of a mod made for it. */
    public static boolean isArmor(Object o) {
        return o instanceof OldArmorItem || o instanceof Item item && OldItemParts.isArmor(item);
    }
}
