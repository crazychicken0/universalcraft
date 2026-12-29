package dev.universalcraft.world;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * tinkers15: Item.getRarity(ItemStack) and Block.appendHoverText(ItemStack, BlockGetter, List, TooltipFlag) as 1.20.1
 * had them, which converted mods override (rules in tinkers15.rules rename the overrides to these hooks; the mixins in
 * dev.universalcraft.world.mixin15 add them to Item and Block and call them where 1.20.1's ItemStack.getRarity and
 * BlockItem.appendHoverText did).
 */
public final class T15ItemHooks {
    private T15ItemHooks() { }

    /** Added to Item. */
    public interface Rarities {
        Rarity universalcraft$getRarity(ItemStack stack);
    }

    /** Added to Block. */
    public interface BlockTooltips {
        void universalcraft$appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag);
    }

    /** 1.20.1's Item.getRarity: the item's rarity, raised one step (to at most epic) if the stack is enchanted. */
    public static Rarity defaultRarity(ItemStack stack) {
        Rarity base = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
        if (!stack.isEnchanted()) return base;
        return switch (base) {
            case COMMON, UNCOMMON -> Rarity.RARE;
            case RARE -> Rarity.EPIC;
            default -> base;
        };
    }

    private static final Map<String, Boolean> OVERRIDES = new ConcurrentHashMap<>();

    /** Whether a class of an item or block declares the hook itself or inherits it from a class other than the game's. */
    public static boolean overrides(Class<?> type, String hook, Class<?> game, Class<?>... params) {
        return OVERRIDES.computeIfAbsent(type.getName() + "#" + hook, k -> {
            try {
                return type.getMethod(hook, params).getDeclaringClass() != game;
            } catch (NoSuchMethodException e) {
                return false;
            } catch (NoClassDefFoundError e) {
                // Another of its methods names a class that is not on this side, which stops all reflection on it.
                for (Class<?> c = type; c != null && c != game; c = c.getSuperclass()) {
                    if (dev.universalcraft.forge.ForgeItemHooks.declares(c, hook, params)) return true;
                }
                return false;
            }
        });
    }
}
