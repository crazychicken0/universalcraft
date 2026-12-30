package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.EquipmentDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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
 * as Equippable does. The members have the names mods use.
 *
 * <p>Not covered: how it looks when worn. 1.20.1 drew armour from the material's name; the game now draws an
 * equipment asset, which old mods do not have (Forge mods draw their own through client hooks).
 */
public class OldArmorItem extends Item implements OldItemParts.Answers {
    /** ArmorItem.Type, with the slot and name of each piece. */
    public enum Type {
        HELMET(EquipmentSlot.HEAD, "helmet", ArmorType.HELMET),
        CHESTPLATE(EquipmentSlot.CHEST, "chestplate", ArmorType.CHESTPLATE),
        LEGGINGS(EquipmentSlot.LEGS, "leggings", ArmorType.LEGGINGS),
        BOOTS(EquipmentSlot.FEET, "boots", ArmorType.BOOTS);

        /** Compatibility field used by newer code; BODY is not an old enum value, so preserve legacy ordinals. */
        public static final Type BODY = BOOTS;

        public static final Type field_41934 = HELMET;
        public static final Type field_41935 = CHESTPLATE;
        public static final Type field_41936 = LEGGINGS;
        public static final Type field_41937 = BOOTS;

        private final EquipmentSlot field_41938;
        private final String field_41939;
        private final ArmorType now;

        Type(EquipmentSlot slot, String name, ArmorType now) {
            this.field_41938 = slot;
            this.field_41939 = name;
            this.now = now;
        }

        /** getSlot */
        public EquipmentSlot method_48399() { return field_41938; }
        /** getName */
        public String method_48400() { return field_41939; }

        /** The game's ArmorType for this piece. */
        public ArmorType armorType() { return now; }
    }

    protected final Type field_41933;
    private final int field_7878;
    private final float field_7877;
    protected final float field_21976;
    protected final OldArmorMaterial field_7881;

    public OldArmorItem(OldArmorMaterial material, Type type, Item.Properties properties) {
        super(properties(material, type, properties));
        this.field_7881 = material;
        this.field_41933 = type;
        this.field_7878 = material.method_48403(type);
        this.field_7877 = material.method_7700();
        this.field_21976 = material.method_24355();
    }

    private static Item.Properties properties(OldArmorMaterial material, Type type, Item.Properties properties) {
        properties = OldItemParts.defaultDurability(properties, material.method_48402(type));
        properties = OldItemParts.enchantable(properties, material.method_7699());
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(type.method_48399());
        // The ids the game gives armour modifiers per piece, so that two pieces for one slot replace each other.
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + type.armorType().getName());
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, material.method_48403(type), AttributeModifier.Operation.ADD_VALUE), group)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, material.method_7700(), AttributeModifier.Operation.ADD_VALUE), group);
        if (material.method_24355() > 0) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, material.method_24355(), AttributeModifier.Operation.ADD_VALUE), group);
        }
        Equippable.Builder equip = Equippable.builder(type.method_48399());
        SoundEvent sound = material.method_7698();
        if (sound != null) equip.setEquipSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound));
        return properties.attributes(modifiers.build()).component(DataComponents.EQUIPPABLE, equip.build());
    }

    /** dispenseArmor: puts the stack on a living entity in front of the dispenser, if one can wear it. */
    public static boolean method_7684(BlockSource source, ItemStack stack) {
        return EquipmentDispenseItemBehavior.dispenseEquipment(source, stack);
    }

    /** getType */
    public Type method_48398() { return field_41933; }
    /** getMaterial */
    public OldArmorMaterial method_7686() { return field_7881; }
    /** getDefense */
    public int method_7687() { return field_7878; }
    /** getToughness */
    public float method_26353() { return field_7877; }
    /** getEquipmentSlot (Equipable) */
    public EquipmentSlot method_7685() { return field_41933.method_48399(); }
    /** getEquipSound (Equipable) */
    public SoundEvent method_31570() { return field_7881.method_7698(); }
    /** getEnchantmentValue */
    public int method_7837() { return field_7881.method_7699(); }
    /** isEnchantable(ItemStack), Item's answer */
    public boolean method_7870(ItemStack stack) { return OldItemParts.oldIsEnchantable(this); }
    /** isValidRepairItem: the material's repair material (Item's own answer was no). */
    public boolean method_7878(ItemStack stack, ItemStack repair) { return field_7881.method_7695().test(repair); }

    @Override public boolean universalcraft$isEnchantable(ItemStack stack) { return method_7870(stack); }
    @Override public int universalcraft$enchantmentValue() { return method_7837(); }
    @Override public boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair) { return method_7878(stack, repair); }

    /** As {@link #isArmor}, in a method that then casts to the stand-in: only a stand-in passes. */
    public static boolean isArmorWithCast(Object o) {
        return o instanceof OldArmorItem;
    }

    /** For an instanceof ArmorItem in an old mod: a stand-in, or armour of the game or of a mod made for it. */
    public static boolean isArmor(Object o) {
        return o instanceof OldArmorItem || o instanceof Item item && OldItemParts.isArmor(item);
    }
}
