package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;
import java.util.stream.Stream;

/** Signature fixture for the 26.4 item rules, whose real shims (H26Items, NeoCalls) only compile against 26.4. */
public final class Item26TestShim {
    private Item26TestShim() { }

    public static String plainDescriptionId(Item item) { return ""; }

    public static String orCreateDescriptionId(Item item) { return ""; }

    public static Stream<ItemStack> containerStream(ItemContainerContents contents) { return Stream.empty(); }

    public static Stream<ItemStack> containerNonEmptyStream(ItemContainerContents contents) { return Stream.empty(); }

    public static Iterable<ItemStack> containerNonEmptyItems(ItemContainerContents contents) { return List.of(); }

    public static List<ItemStack> containerNonEmptyItemsCopy(ItemContainerContents contents) { return List.of(); }

    public static int containerSlots(ItemContainerContents contents) { return 0; }

    public static ItemStack containerStackInSlot(ItemContainerContents contents, int slot) { return null; }
}