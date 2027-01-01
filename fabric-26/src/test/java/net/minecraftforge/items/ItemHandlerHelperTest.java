package net.minecraftforge.items;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemHandlerHelperTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Unit tests do not run the registry load that binds item components, so bind them here. */
    private static ItemStack stack(Item item, int count) {
        if (!item.builtInRegistryHolder().areComponentsBound()) {
            item.builtInRegistryHolder().bindComponents(DataComponentMap.builder()
                    .set(DataComponents.MAX_STACK_SIZE, 64).build());
        }
        return new ItemStack(item, count);
    }

    @Test
    void aTakeItemNeverGoesIntoAnUnrelatedPreferredSlot() {
        // Tinkers' casting table hands its live result stack to giveItemToPlayer with the selected slot as the
        // preferred slot. The old shim used Inventory.add(slot, stack), which grew the raw iron in slot 1 from 1 to 2
        // and lost the brass ingot.
        var inventory = new ItemStackHandler(3);
        inventory.setStackInSlot(1, stack(Items.IRON_INGOT, 1));
        var brass = stack(Items.GOLD_INGOT, 1);

        ItemStack remainder = ItemHandlerHelper.insertIntoPlayer(inventory, brass, 1);

        assertTrue(remainder.isEmpty(), "the ingot fits in an empty slot");
        assertEquals(1, inventory.getStackInSlot(1).getCount(), "the preferred slot keeps its raw iron only");
        assertSame(Items.IRON_INGOT, inventory.getStackInSlot(1).getItem());
        assertEquals(1, brass.getCount(), "the caller's stack object is not changed");
        int placed = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.getItem() == Items.GOLD_INGOT) placed += stack.getCount();
        }
        assertEquals(1, placed, "the ingot is somewhere in the inventory");
    }

    @Test
    void matchingItemsStillFillThePreferredSlotFirst() {
        var inventory = new ItemStackHandler(3);
        inventory.setStackInSlot(1, stack(Items.IRON_INGOT, 10));
        var iron = stack(Items.IRON_INGOT, 5);

        ItemStack remainder = ItemHandlerHelper.insertIntoPlayer(inventory, iron, 1);

        assertTrue(remainder.isEmpty());
        assertEquals(15, inventory.getStackInSlot(1).getCount());
        assertTrue(inventory.getStackInSlot(0).isEmpty(), "slot 1 had room, so slot 0 stays empty");
    }

    @Test
    void whatDoesNotFitIsReturnedAndTheInputIsUntouched() {
        var inventory = new ItemStackHandler(1);
        inventory.setStackInSlot(0, stack(Items.IRON_INGOT, 64));
        var gold = stack(Items.GOLD_INGOT, 2);

        ItemStack remainder = ItemHandlerHelper.insertIntoPlayer(inventory, gold, 0);

        assertSame(gold, remainder);
        assertEquals(2, gold.getCount());
        assertEquals(64, inventory.getStackInSlot(0).getCount());
        assertSame(Items.IRON_INGOT, inventory.getStackInSlot(0).getItem());
    }
}
