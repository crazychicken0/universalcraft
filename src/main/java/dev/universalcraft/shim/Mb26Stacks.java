package dev.universalcraft.shim;

import java.lang.reflect.Method;
import java.text.DecimalFormat;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.phys.AABB;

/**
 * members26: ItemStack members of 1.20.1 (vanilla and Forge's IForgeItemStack) that later versions lack (rules in
 * members26.rules). Forge's per-stack methods ask the item's Forge hook when an old mod's item overrides it
 * (Mb26Forge), otherwise they give Forge's default.
 */
public final class Mb26Stacks {
    private static final Class<?>[] CAN_EQUIP = {ItemStack.class, EquipmentSlot.class, Entity.class};
    private static final Class<?>[] SNEAK = {ItemStack.class, LevelReader.class, BlockPos.class, Player.class};
    private static final Class<?>[] ENCHANT_LEVEL = {ItemStack.class, Enchantment.class};
    private static final Class<?>[] FOOD = {ItemStack.class, LivingEntity.class};
    private static final Class<?>[] SWEEP = {ItemStack.class, Player.class, Entity.class};
    private static final Class<?>[] PIGLINS = {ItemStack.class, LivingEntity.class};
    private static final Class<?>[] USE_FIRST = {ItemStack.class, UseOnContext.class};

    private Mb26Stacks() { }

    private static Method hook(ItemStack stack, String name, Class<?>[] params) {
        return Mb26Forge.hook(Item.class, stack.getItem().getClass(), name, params);
    }

    /** The field ItemStack.tag (read through Forge's access transformer): the stack's tag, as WorldStacks keeps it. */
    public static CompoundTag tag(ItemStack stack) {
        return WorldStacks.getTag(stack);
    }

    /** Writing ItemStack.tag. */
    public static void setTag(ItemStack stack, CompoundTag tag) {
        WorldStacks.setTag(stack, tag);
    }

    /** ItemStack.ATTRIBUTE_MODIFIER_FORMAT moved to ItemAttributeModifiers (same "#.##" format object). */
    public static DecimalFormat attributeFormat() {
        return ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT;
    }

    /** Forge: ItemStack.canEquip; default, the slot the stack is worn in (MAINHAND for any other) is that slot. */
    public static boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
        Method m = hook(stack, "canEquip", CAN_EQUIP);
        if (m != null) return (Boolean) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, slot, entity});
        Equippable e = stack.get(DataComponents.EQUIPPABLE);
        return (e != null ? e.slot() : EquipmentSlot.MAINHAND) == slot;
    }

    /** Forge: ItemStack.doesSneakBypassUse; true for an empty stack, else the item's answer (default false). */
    public static boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        if (stack.isEmpty()) return true;
        Method m = hook(stack, "doesSneakBypassUse", SNEAK);
        return m != null && (Boolean) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, level, pos, player});
    }

    /** Forge: ItemStack.getEnchantmentLevel; default, the level in the stack's enchantments. */
    public static int enchantmentLevel(ItemStack stack, Enchantment enchantment) {
        Method m = hook(stack, "getEnchantmentLevel", ENCHANT_LEVEL);
        if (m != null) return (Integer) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, enchantment});
        return WorldMore.stackLevel(enchantment, stack);
    }

    /** Forge: ItemStack.getFoodProperties(entity); default, the item's food (the stack's food component now). */
    public static FoodProperties foodProperties(ItemStack stack, LivingEntity entity) {
        Method m = hook(stack, "getFoodProperties", FOOD);
        if (m != null) return (FoodProperties) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, entity});
        return stack.get(DataComponents.FOOD);
    }

    /** Forge: ItemStack.getSweepHitBox; default, the target's box grown by 1, 0.25, 1. */
    public static AABB sweepHitBox(ItemStack stack, Player player, Entity target) {
        Method m = hook(stack, "getSweepHitBox", SWEEP);
        if (m != null) return (AABB) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, player, target});
        return target.getBoundingBox().inflate(1.0D, 0.25D, 1.0D);
    }

    /** Forge: ItemStack.makesPiglinsNeutral; default, golden armor (the piglin-safe armor tag now). */
    public static boolean piglinsNeutral(ItemStack stack, LivingEntity wearer) {
        Method m = hook(stack, "makesPiglinsNeutral", PIGLINS);
        if (m != null) return (Boolean) Mb26Forge.call(m, stack.getItem(), new Object[]{stack, wearer});
        return stack.is(ItemTags.PIGLIN_SAFE_ARMOR);
    }

    /** ItemStack.hasAdventureModePlaceTagForBlock(registry, block): canPlaceOnBlockInAdventureMode. */
    public static boolean placeTagForBlock(ItemStack stack, Registry<Block> blocks, BlockInWorld block) {
        return stack.canPlaceOnBlockInAdventureMode(block);
    }

    /**
     * Forge: ItemStack.onItemUseFirst; as Forge: refused (PASS) where an adventure-mode player may not place, else the
     * item's hook (default PASS), and SUCCESS counts as a use of the item.
     */
    public static InteractionResult itemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        BlockInWorld block = new BlockInWorld(context.getLevel(), context.getClickedPos(), false);
        if (player != null && !player.getAbilities().mayBuild && !stack.canPlaceOnBlockInAdventureMode(block)) return InteractionResult.PASS;
        Item item = stack.getItem();
        Method m = hook(stack, "onItemUseFirst", USE_FIRST);
        InteractionResult result = m != null ? (InteractionResult) Mb26Forge.call(m, item, new Object[]{stack, context}) : InteractionResult.PASS;
        if (player != null && result == InteractionResult.SUCCESS) player.awardStat(Stats.ITEM_USED.get(item));
        return result;
    }

    /**
     * ItemStack.hurt(amount, random, player) of 1.20.1: damages without breaking and says whether the stack is now
     * broken. Unbreaking (now the enchantments' durability effects) needs a level, so it applies when a player is given.
     */
    public static boolean hurt(ItemStack stack, int amount, RandomSource random, ServerPlayer player) {
        if (!stack.isDamageableItem()) return false;
        if (amount > 0 && player != null && player.level() instanceof ServerLevel level) {
            amount = EnchantmentHelper.processDurabilityChange(level, stack, amount);
        }
        int damage = stack.getDamageValue() + amount;
        if (player != null && amount != 0) CriteriaTriggers.ITEM_DURABILITY_CHANGED.trigger(player, stack, damage);
        if (amount <= 0) return false;
        stack.setDamageValue(damage);
        return damage >= stack.getMaxDamage();
    }

    /** ItemStack.hurtEnemy(target, player) of 1.20.1: the item's hit, then what follows it (weapon wear) since 1.20.5. */
    public static void hurtEnemy(ItemStack stack, LivingEntity target, Player player) {
        stack.hurtEnemy(target, player);
        stack.postHurtEnemy(target, player);
    }

    /** ItemStack.getEnchantmentTags(): the enchantments in the old list form ({id, lvl}), a copy. */
    public static ListTag enchantmentTags(ItemStack stack) {
        ListTag out = new ListTag();
        for (var e : stack.getEnchantments().entrySet()) {
            Holder<Enchantment> h = e.getKey();
            if (h.unwrapKey().isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putString("id", h.unwrapKey().get().location().toString());
            t.putShort("lvl", (short) e.getIntValue());
            out.add(t);
        }
        return out;
    }
}
