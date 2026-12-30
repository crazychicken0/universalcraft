package dev.universalcraft.client.c32;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * client32: Forge's client-side item hooks (IForgeItem), which C32ItemMixin adds to Item with Forge's defaults and the
 * client32 mixins call where Forge's patched client called them. As with hooks26, the game is steered through a hook only
 * when the item's class overrides it; everything else keeps the game's own behaviour.
 */
public final class C32ClientHooks {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<Class<?>> FAILED_TOOLTIPS = ConcurrentHashMap.newKeySet();

    private C32ClientHooks() { }

    /** Logs a broken item's appendHoverText LinkageError once per item class. */
    public static void tooltipFailed(Item item, LinkageError error) {
        Class<?> type = item.getClass();
        if (FAILED_TOOLTIPS.add(type)) {
            LOG.warn("Skipping extra tooltip lines for {} due to linkage error: {}", type.getName(), error.toString());
        }
    }

    /** Implemented by Item through C32ItemMixin. */
    public interface ItemHooks {
        /** Forge's hook; the argument is a Consumer of IClientItemExtensions. */
        void initializeClient(Consumer<?> consumer);

        /** What the item gave initializeClient, asked once; null if it gave nothing. */
        @Nullable Object universalcraft$itemClientExtensions();

        int getDefaultTooltipHideFlags(ItemStack stack);

        boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged);

        boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack);
    }

    private static ItemHooks hooks(Item item) {
        return (ItemHooks) item;
    }

    /** Forge's IClientItemExtensions.of(item): what the item's initializeClient gave, else the defaults. */
    public static IClientItemExtensions extensions(Item item) {
        return item instanceof ItemHooks h && h.universalcraft$itemClientExtensions() instanceof IClientItemExtensions e ? e : IClientItemExtensions.DEFAULT;
    }

    // ---- tooltip hide flags ----

    /**
     * 1.20.1's ItemStack.TooltipPart masks and the components whose tooltip lines each one hid. ADDITIONAL hid what
     * items added in appendHoverText; the game's own such lines are components now (listed). A mod item's own
     * appendHoverText lines are not hidden by it.
     */
    private static final List<List<DataComponentType<?>>> PARTS = List.of(
            List.of(DataComponents.ENCHANTMENTS),
            List.of(DataComponents.ATTRIBUTE_MODIFIERS),
            List.of(DataComponents.UNBREAKABLE),
            List.of(DataComponents.CAN_BREAK),
            List.of(DataComponents.CAN_PLACE_ON),
            List.of(DataComponents.STORED_ENCHANTMENTS, DataComponents.POTION_CONTENTS, DataComponents.WRITTEN_BOOK_CONTENT,
                    DataComponents.FIREWORKS, DataComponents.FIREWORK_EXPLOSION, DataComponents.BANNER_PATTERNS, DataComponents.INSTRUMENT,
                    DataComponents.JUKEBOX_PLAYABLE, DataComponents.CONTAINER, DataComponents.CHARGED_PROJECTILES, DataComponents.BUNDLE_CONTENTS),
            List.of(DataComponents.DYED_COLOR),
            List.of(DataComponents.TRIM));

    /** The tooltip parts the mask hides, added to the display. */
    public static TooltipDisplay hide(TooltipDisplay display, int flags) {
        for (int bit = 0; bit < PARTS.size(); bit++) {
            if ((flags & (1 << bit)) == 0) continue;
            for (DataComponentType<?> type : PARTS.get(bit)) display = display.withHidden(type, true);
        }
        return display;
    }

    /**
     * ItemStack.addDetailsToTooltip's display: Forge took the stack's HideFlags tag, else the item's
     * getDefaultTooltipHideFlags. The tag became the stack's own tooltip display component, which is left alone.
     */
    public static TooltipDisplay tooltipDisplay(ItemStack stack, TooltipDisplay display) {
        if (stack.isEmpty() || !ForgeItemHooks.overrides(stack.getItem(), "getDefaultTooltipHideFlags", ItemStack.class)) return display;
        if (!Objects.equals(stack.get(DataComponents.TOOLTIP_DISPLAY), stack.getItem().components().get(DataComponents.TOOLTIP_DISPLAY))) return display;
        return hide(display, hooks(stack.getItem()).getDefaultTooltipHideFlags(stack));
    }

    // ---- first person re-equip ----

    /** Forge's ForgeHooksClient.slotMainHand. */
    private static int slotMainHand = 0;

    /**
     * Whether the first person renderer takes the new stack without the re-equip animation, as Forge's
     * ForgeHooksClient.shouldCauseReequipAnimation decided it (the slot counts as changed only for the main hand);
     * null leaves it to the game (an empty stack, or an item that keeps Forge's default).
     */
    public static @Nullable Boolean instantReplace(ItemStack current, ItemStack next, boolean mainHand, int selectedSlot) {
        if (current.isEmpty() || next.isEmpty()) return null;
        boolean changed = false;
        if (mainHand) {
            changed = selectedSlot != slotMainHand;
            slotMainHand = selectedSlot;
        }
        if (!ForgeItemHooks.overrides(current.getItem(), "shouldCauseReequipAnimation", ItemStack.class, ItemStack.class, boolean.class)) return null;
        return !hooks(current.getItem()).shouldCauseReequipAnimation(current, next, changed);
    }

    // ---- block breaking ----

    /**
     * MultiPlayerGameMode.sameDestroyTarget's "same tool" test, as Forge's patch made it: the breaking item's
     * shouldCauseBlockBreakReset. Null leaves it to the game.
     */
    public static @Nullable Boolean sameTool(ItemStack destroying, ItemStack now) {
        if (destroying.isEmpty() || now.isEmpty()) return null;
        if (!ForgeItemHooks.overrides(destroying.getItem(), "shouldCauseBlockBreakReset", ItemStack.class, ItemStack.class)) return null;
        return !hooks(destroying.getItem()).shouldCauseBlockBreakReset(destroying, now);
    }

    // ---- Forge's defaults ----

    /** IForgeItem.shouldCauseReequipAnimation: !oldStack.equals(newStack), which is identity for stacks. */
    public static boolean defaultReequip(ItemStack oldStack, ItemStack newStack) {
        return oldStack != newStack;
    }

    /** IForgeItem.shouldCauseBlockBreakReset: not the same item with the same tag and damage, which components cover now. */
    public static boolean defaultBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !ItemStack.isSameItemSameComponents(newStack, oldStack);
    }
}
