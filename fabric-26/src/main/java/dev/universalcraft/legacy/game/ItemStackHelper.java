package dev.universalcraft.legacy.game;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

public final class ItemStackHelper {
    public static CompoundTag func_191282_a(CompoundTag tag, NonNullList<ItemStack> list) {
        ListTag items = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).isEmpty()) continue;
            CompoundTag item = LStack.func_77955_b(list.get(i), new CompoundTag());
            item.putByte("Slot", (byte) i);
            items.add(item);
        }
        tag.put("Items", items);
        return tag;
    }

    public static void func_191283_b(CompoundTag tag, NonNullList<ItemStack> list) {
        ListTag items = tag.getListOrEmpty("Items");
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompoundOrEmpty(i).copy();
            int slot = item.getByteOr("Slot", (byte) 0) & 255;
            item.remove("Slot");
            if (slot < list.size()) list.set(slot, LStack.create(item));
        }
    }

    public static ItemStack func_188382_a(java.util.List<ItemStack> list, int slot, int count) {
        return ContainerHelper.removeItem(list, slot, count);
    }

    public static ItemStack func_188383_a(java.util.List<ItemStack> list, int slot) {
        return ContainerHelper.takeItem(list, slot);
    }
}
