package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeCurativeItems;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Forge's curative items (rules/tinkers7.rules; see ForgeCurativeItems). */
public final class T7Effects {
    private T7Effects() { }

    public static List<ItemStack> curativeItems(MobEffectInstance e) {
        return ((ForgeCurativeItems.Instance) e).universalcraft$curativeItems();
    }

    public static void setCurativeItems(MobEffectInstance e, List<ItemStack> items) {
        ((ForgeCurativeItems.Instance) e).universalcraft$setCurativeItems(items);
    }

    /** Whether one of the instance's curative items is the stack's item. */
    public static boolean isCurativeItem(MobEffectInstance e, ItemStack stack) {
        for (ItemStack c : curativeItems(e)) if (c.getItem() == stack.getItem()) return true;
        return false;
    }

    public static void addCurativeItem(MobEffectInstance e, ItemStack stack) {
        if (!isCurativeItem(e, stack)) curativeItems(e).add(stack);
    }

    /** MobEffect.getCurativeItems, as a call (mods' overrides become universalcraft$getCurativeItems). */
    public static List<ItemStack> effectCurativeItems(MobEffect effect) {
        return ((ForgeCurativeItems.Effect) effect).universalcraft$getCurativeItems();
    }

    /**
     * LivingEntity.curePotionEffects: on the server, removes every effect the item is a curative item of, as the game
     * removes one effect (with its removal callbacks), and says whether any was. Forge also asked MobEffectEvent.Remove,
     * which UniversalCraft does not have, so no listener can be missed.
     */
    public static boolean curePotionEffects(LivingEntity entity, ItemStack curativeItem) {
        if (entity.level().isClientSide()) return false;
        boolean ret = false;
        for (MobEffectInstance effect : new ArrayList<>(entity.getActiveEffects())) {
            if (isCurativeItem(effect, curativeItem) && entity.removeEffect(effect.getEffect())) ret = true;
        }
        return ret;
    }
}