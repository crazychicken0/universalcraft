package dev.universalcraft.shim;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * tinkers24: game enum constants renamed since 1.20.5. Mods older than that read and write them by their old names
 * (data files, config, network), so those mods are told the old name and may ask by it.
 */
public final class T24Enums {
    private T24Enums() {
    }

    public static String name(Enum<?> value) {
        if (value instanceof AttributeModifier.Operation o) {
            return switch (o) {
                case ADD_VALUE -> "ADDITION";
                case ADD_MULTIPLIED_BASE -> "MULTIPLY_BASE";
                case ADD_MULTIPLIED_TOTAL -> "MULTIPLY_TOTAL";
            };
        }
        return value.name();
    }

    /** EquipmentSlot.values() as it was before 1.20.5: the body and saddle slots came later, and mods size arrays by it. */
    public static net.minecraft.world.entity.EquipmentSlot[] equipmentSlots() {
        return java.util.Arrays.copyOf(net.minecraft.world.entity.EquipmentSlot.values(), 6);
    }

    public static AttributeModifier.Operation operationValueOf(String name) {
        return switch (name) {
            case "ADDITION" -> AttributeModifier.Operation.ADD_VALUE;
            case "MULTIPLY_BASE" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "MULTIPLY_TOTAL" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> AttributeModifier.Operation.valueOf(name);
        };
    }
}