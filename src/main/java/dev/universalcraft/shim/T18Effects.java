package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Locale;

/** tinkers18: MobEffect.addAttributeModifier with 1.20.1's attribute and UUID string. */
public final class T18Effects {
    private T18Effects() {
    }

    public static MobEffect addModifier(MobEffect effect, Attribute attribute, String uuid, double amount,
                                        AttributeModifier.Operation operation) {
        return effect.addAttributeModifier(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute),
                ResourceLocation.fromNamespaceAndPath("universalcraft", "effect/" + uuid.toLowerCase(Locale.ROOT)),
                amount, operation);
    }
}
