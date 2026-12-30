package dev.universalcraft.shim;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

/** tinkers19: smaller 1.20.1 members (tinkers19.rules). */
public final class T19Misc {
    private T19Misc() {
    }

    /** Enchantment.slots: the slots the enchantment works in. Data-driven now, so asked of each slot. */
    public static EquipmentSlot[] enchantmentSlots(Enchantment enchantment) {
        List<EquipmentSlot> slots = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (enchantment.matchingSlot(slot)) {
                slots.add(slot);
            }
        }
        return slots.toArray(new EquipmentSlot[0]);
    }

    private static final Map<Enchantment, EquipmentSlot[]> SLOT_OVERRIDES = Collections.synchronizedMap(new IdentityHashMap<>());

    /**
     * Enchantment.slots = ...: Tinkers' config makes an enchantment work in other slots. The override lives beside the
     * enchantment object (a reload makes new objects, so the config has to be applied again, as it is on every config
     * reload) and Enchantment.matchingSlot asks it (T19EnchantmentMixin).
     */
    public static void setEnchantmentSlots(Enchantment enchantment, EquipmentSlot[] slots) {
        SLOT_OVERRIDES.put(enchantment, slots.clone());
    }

    /** Whether the override set by setEnchantmentSlots has the slot; null when there is none. */
    public static Boolean overrideAllows(Enchantment enchantment, EquipmentSlot slot) {
        EquipmentSlot[] slots = SLOT_OVERRIDES.get(enchantment);
        if (slots == null && !SLOT_OVERRIDES.isEmpty()) {
            Enchantment early = WorldMore.standIn(enchantment);
            if (early != null) slots = SLOT_OVERRIDES.get(early);
        }
        return slots == null ? null : Arrays.asList(slots).contains(slot);
    }

    /** The ids vanilla 1.20.1 gave the base attack damage and speed modifiers (WorldEntities maps them to the game's ids). */
    public static final UUID BASE_ATTACK_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    public static final UUID BASE_ATTACK_SPEED = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    public static UUID baseAttackDamage() {
        return BASE_ATTACK_DAMAGE;
    }

    public static UUID baseAttackSpeed() {
        return BASE_ATTACK_SPEED;
    }

    private static final EnumMap<OldArmorItem.Type, UUID> ARMOR_IDS = new EnumMap<>(OldArmorItem.Type.class);

    static {
        ARMOR_IDS.put(OldArmorItem.Type.BOOTS, UUID.fromString("845DB27C-C624-495F-8C9F-6020A9A58B6B"));
        ARMOR_IDS.put(OldArmorItem.Type.LEGGINGS, UUID.fromString("D8499B04-0E66-4726-AB29-64469D734E0D"));
        ARMOR_IDS.put(OldArmorItem.Type.CHESTPLATE, UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E"));
        ARMOR_IDS.put(OldArmorItem.Type.HELMET, UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150"));
        // ArmorType.BODY is a 26.4 addition; keep the returned per-type map complete on newer targets too.
        ARMOR_IDS.put(OldArmorItem.Type.BODY, UUID.fromString("1C1B627D-642A-4AE7-8C11-62274A3A50C2"));
    }

    /** ArmorItem.ARMOR_MODIFIER_UUID_PER_TYPE: vanilla 1.20.1's modifier id for each armour piece. */
    public static EnumMap<OldArmorItem.Type, UUID> armorModifierIds() {
        return new EnumMap<>(ARMOR_IDS);
    }
}
