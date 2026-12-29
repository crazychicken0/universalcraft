package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.ItemFlattened;
import dev.universalcraft.legacy.Block;
import dev.universalcraft.legacy.Components;
import dev.universalcraft.legacy.Item;
import dev.universalcraft.legacy.Legacy;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A stack is the game's own. Its old metadata is its damage for items that wear, else a component of ours. */
public final class LStack {
    public static ItemStack create(Item item) {
        return create(item, 1, 0);
    }

    public static ItemStack create(Item item, int count) {
        return create(item, count, 0);
    }

    public static ItemStack create(Item item, int count, int meta) {
        if (item == null) return ItemStack.EMPTY;
        if (item.peer == null) Legacy.early(item);
        if (item.peer == null) return ItemStack.EMPTY;
        if (item instanceof ItemFlattened split) return new ItemStack(split.kind(meta), count);
        ItemStack stack = new ItemStack(item.peer, count);
        if (meta != 0) func_77964_b(stack, meta);
        return stack;
    }

    public static ItemStack create(Block block) {
        return create(block, 1, 0);
    }

    public static ItemStack create(Block block, int count) {
        return create(block, count, 0);
    }

    public static ItemStack create(Block block, int count, int meta) {
        return create(Item.func_150898_a(block), count, meta);
    }

    public static ItemStack create(CompoundTag tag) {
        return tag.isEmpty() ? ItemStack.EMPTY : ItemStack.CODEC.parse(Legacy.ops(), tag).result().orElse(ItemStack.EMPTY);
    }

    public static CompoundTag func_77955_b(ItemStack stack, CompoundTag into) {
        if (!stack.isEmpty()) {
            Tag written = ItemStack.CODEC.encodeStart(Legacy.ops(), stack).getOrThrow();
            into.merge((CompoundTag) written);
        }
        return into;
    }

    public static ItemStack field_190927_a() {
        return ItemStack.EMPTY;
    }

    public static Item func_77973_b(ItemStack s) {
        return Item.of(s.getItem());
    }

    public static int func_190916_E(ItemStack s) {
        return s.getCount();
    }

    public static boolean func_190926_b(ItemStack s) {
        return s.isEmpty();
    }

    public static void func_190920_e(ItemStack s, int n) {
        s.setCount(n);
    }

    public static void func_190917_f(ItemStack s, int n) {
        s.grow(n);
    }

    public static void func_190918_g(ItemStack s, int n) {
        s.shrink(n);
    }

    public static ItemStack func_77979_a(ItemStack s, int n) {
        return s.split(n);
    }

    public static ItemStack func_77946_l(ItemStack s) {
        ItemStack copy = s.copy();
        CompoundTag tag = copy.get(Components.TAG);
        if (tag != null) copy.set(Components.TAG, tag.copy());
        return copy;
    }

    public static int func_77976_d(ItemStack s) {
        return s.getMaxStackSize();
    }

    public static int func_77958_k(ItemStack s) {
        return s.getMaxDamage();
    }

    public static int func_77960_j(ItemStack s) {
        if (ItemFlattened.shared(s.getItem()) != null) return ItemFlattened.shared(s.getItem()).number(s.getItem());
        return s.isDamageableItem() ? s.getDamageValue() : s.getOrDefault(Components.META, 0);
    }

    public static int func_77952_i(ItemStack s) {
        return func_77960_j(s);
    }

    public static void func_77964_b(ItemStack s, int meta) {
        if (s.isDamageableItem()) s.setDamageValue(meta);
        else if (meta == 0) s.remove(Components.META);
        else s.set(Components.META, meta);
    }

    public static CompoundTag func_77978_p(ItemStack s) {
        return s.get(Components.TAG);
    }

    public static boolean func_77942_o(ItemStack s) {
        return s.has(Components.TAG);
    }

    public static void func_77982_d(ItemStack s, CompoundTag tag) {
        if (tag == null) s.remove(Components.TAG);
        else s.set(Components.TAG, tag);
    }

    public static void func_77983_a(ItemStack s, String key, Tag value) {
        CompoundTag tag = s.get(Components.TAG);
        if (tag == null) s.set(Components.TAG, tag = new CompoundTag());
        tag.put(key, value);
    }

    public static void func_77972_a(ItemStack s, int damage, net.minecraft.world.entity.LivingEntity user) {
        s.hurtAndBreak(damage, user, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    public static String func_82833_r(ItemStack s) {
        return s.getHoverName().getString();
    }

    public static boolean func_82837_s(ItemStack s) {
        return s.has(DataComponents.CUSTOM_NAME);
    }

    public static ItemStack func_151001_c(ItemStack s, String name) {
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return s;
    }
}
