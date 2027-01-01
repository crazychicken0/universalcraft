package dev.universalcraft.shim;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ItemProperties of 1.20.1: the values a model file's "overrides" compare against. 26.4 replaced them with item model
 * definitions; old models that Forge's loaders read still choose by them ({@link ModelsItemOverrides}).
 */
public final class C27ItemProperties {
    private static final Map<Item, Map<Identifier, RangeSelectItemModelProperty>> ITEMS = new ConcurrentHashMap<>();
    private static final Map<Identifier, RangeSelectItemModelProperty> GENERIC = new ConcurrentHashMap<>();

    private C27ItemProperties() {
    }

    public static void register(Item item, Identifier name, RangeSelectItemModelProperty property) {
        ITEMS.computeIfAbsent(item, i -> new ConcurrentHashMap<>()).put(name, property);
    }

    public static void registerGeneric(Identifier name, RangeSelectItemModelProperty property) {
        GENERIC.put(name, property);
    }

    public static void registerClamped(Item item, Identifier name, C27ClampedItemProperty property) {
        register(item, name, property);
    }

    public static C27ClampedItemProperty registerGenericClamped(Identifier name, C27ClampedItemProperty property) {
        registerGeneric(name, property);
        return property;
    }

    /** The value of the property for the stack; 0 for one nobody registered. */
    static float value(Identifier name, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
        Map<Identifier, RangeSelectItemModelProperty> own = ITEMS.get(stack.getItem());
        RangeSelectItemModelProperty property = own == null ? null : own.get(name);
        if (property == null) property = GENERIC.get(name);
        if (property != null) return property.get(stack, level, entity, seed);
        switch (name.getPath()) {
            case "damaged":
                return stack.isDamaged() ? 1 : 0;
            case "damage":
                return stack.getMaxDamage() == 0 ? 0 : (float) stack.getDamageValue() / stack.getMaxDamage();
            case "lefthanded":
                return entity != null && entity.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT ? 1 : 0;
            case "custom_model_data": {
                CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                Float first = data == null ? null : data.getFloat(0);
                return first == null ? 0 : first;
            }
            default:
                C27Render.once("property:" + name, "no item property " + name + " is registered for " + stack.getItem() + "; model overrides by it do not apply");
                return 0;
        }
    }
}
