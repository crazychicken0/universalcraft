// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.items;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ItemHandlerHelper {
    public ItemHandlerHelper() {
    }

    public static ItemStack insertItem(IItemHandler dest, ItemStack stack, boolean simulate) {
        if (dest == null || stack.isEmpty())
            return stack;

        for (int i = 0; i < dest.getSlots(); i++) {
            stack = dest.insertItem(i, stack, simulate);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }

        return stack;
    }

    public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty())
            return false;

        if (!a.isStackable())
            return false;

        return ItemStack.isSameItemSameComponents(a, b);
    }

    public static boolean canItemStacksStackRelaxed(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty())
            return false;

        if (a.getMaxStackSize() <= 1)
            return false;

        return ItemStack.isSameItemSameComponents(a, b);
    }

    public static ItemStack copyStackWithSize(ItemStack stack, int size) {
        if (size == 0)
            return ItemStack.EMPTY;
        return stack.copyWithCount(size);
    }

    public static ItemStack insertItemStacked(IItemHandler inventory, ItemStack stack, boolean simulate) {
        if (inventory == null || stack.isEmpty())
            return stack;

        // try to fill slots that already hold a stackable match
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack slot = inventory.getStackInSlot(i);
            if (canItemStacksStack(stack, slot)) {
                stack = inventory.insertItem(i, stack, simulate);
                if (stack.isEmpty())
                    return ItemStack.EMPTY;
            }
        }

        // then try empty slots
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack slot = inventory.getStackInSlot(i);
            if (slot.isEmpty()) {
                stack = inventory.insertItem(i, stack, simulate);
                if (stack.isEmpty())
                    return ItemStack.EMPTY;
            }
        }

        return stack;
    }

    public static void giveItemToPlayer(Player player, ItemStack stack) {
        giveItemToPlayer(player, stack, -1);
    }

    /**
     * Forge's insertion order for a player: the preferred slot first, then the other slots. The input stack is never
     * changed: mods pass the live stack of a container, and vanilla Inventory.add(int, ItemStack) would grow whatever
     * is in the preferred slot and shrink the caller's stack to match.
     */
    public static ItemStack insertIntoPlayer(IItemHandler inventory, ItemStack stack, int preferredSlot) {
        ItemStack remainder = stack;
        if (preferredSlot >= 0 && preferredSlot < inventory.getSlots()) {
            remainder = inventory.insertItem(preferredSlot, remainder, false);
        }
        if (!remainder.isEmpty()) {
            remainder = insertItemStacked(inventory, remainder, false);
        }
        return remainder;
    }

    public static void giveItemToPlayer(Player player, ItemStack stack, int preferredSlot) {
        if (stack.isEmpty())
            return;

        Level level = player.level();
        int initialCount = stack.getCount();
        ItemStack remainder = insertIntoPlayer(
                new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(player.getInventory()), stack, preferredSlot);

        if (remainder.getCount() < initialCount) {
            level.playSound(null, player.getX(), player.getY() + 0.5, player.getZ(),
                    SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
        }

        if (!remainder.isEmpty() && !level.isClientSide()) {
            dev.universalcraft.forge.ForgeGame.drop(player, remainder);
        }
    }

    public static int calcRedstoneFromInventory(IItemHandler inv) {
        if (inv == null)
            return 0;

        int slots = inv.getSlots();
        int nonEmpty = 0;
        float sum = 0.0F;

        for (int i = 0; i < slots; i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (!stack.isEmpty()) {
                sum += (float) stack.getCount() / (float) Math.min(inv.getSlotLimit(i), stack.getMaxStackSize());
                nonEmpty++;
            }
        }

        sum /= (float) slots;
        return (int) Math.floor(sum * 14.0F) + (nonEmpty > 0 ? 1 : 0);
    }
}
