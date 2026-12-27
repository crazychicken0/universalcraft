package dev.universalcraft.shim;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** MobEffect's attribute modifiers as they were before 1.20.2 (screens33-26.rules). Server code may call this. */
public final class S33Effects {
    private S33Effects() {
    }

    /** getAttributeModifiers(): a copy, with the amounts of the first level. */
    public static Map<Attribute, AttributeModifier> modifiers(MobEffect effect) {
        Map<Attribute, AttributeModifier> out = new LinkedHashMap<>();
        effect.createModifiers(0, (attribute, modifier) -> out.put(attribute.value(), modifier));
        return out;
    }

    /** getAttributeModifierValue(amplifier, modifier) as the game answered it. */
    public static double value(MobEffect effect, int amplifier, AttributeModifier modifier) {
        return modifier.amount() * (amplifier + 1);
    }
}