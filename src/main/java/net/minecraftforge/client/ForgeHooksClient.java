package net.minecraftforge.client;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/**
 * The parts of Forge's ForgeHooksClient that mods call to draw armour in layers of their own (tinkers40). Client only.
 */
public final class ForgeHooksClient {
    private ForgeHooksClient() {
    }

    /** The model the item's client extensions give for the slot, or {@code original}. */
    public static Model getArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        Model model = C32ClientHooks.extensions(stack.getItem()).getGenericArmorModel(entity, stack, slot, original);
        return model == null ? original : model;
    }

    /** The texture the item names through IForgeItem.getArmorTexture, or {@code texture}. */
    public static String getArmorTexture(Entity entity, ItemStack stack, String texture, EquipmentSlot slot, String type) {
        for (Method m : stack.getItem().getClass().getMethods()) {
            if (m.getName().equals("getArmorTexture") && m.getParameterCount() == 4 && m.getReturnType() == String.class) {
                try {
                    String name = (String) m.invoke(stack.getItem(), stack, entity, slot, type);
                    return name == null ? texture : name;
                } catch (ReflectiveOperationException e) {
                    return texture;
                }
            }
        }
        return texture;
    }
}
