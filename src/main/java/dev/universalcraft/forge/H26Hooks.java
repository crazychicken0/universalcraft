package dev.universalcraft.forge;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.stats.Stats;
import org.apache.commons.lang3.function.TriConsumer;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * hooks26: more of Forge's IForgeItem, IForgeBlock, IForgeBlockEntity and IForgeEntity hooks, which mixins in
 * {@code dev.universalcraft.forge.hooks26} add to the game with Forge's default answers and call where Forge's patched
 * game called them. The game is steered through a hook only when the object's class overrides it, so everything else
 * keeps the game's own answer.
 */
public final class H26Hooks {
    private H26Hooks() { }

    /** Item's hooks (IForgeItem), and two 1.20.1 Item methods the game lost (renamed to universalcraft$ by hooks26.rules). */
    public interface ItemHooks {
        boolean isRepairable(ItemStack stack);
        @Nullable EquipmentSlot getEquipmentSlot(ItemStack stack);
        InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context);
        boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment);
        boolean isBookEnchantable(ItemStack stack, ItemStack book);
        boolean isEnderMask(ItemStack stack, Player player, EnderMan enderman);
        boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer);
        boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer);
        @Nullable String getCreatorModId(ItemStack stack);
        Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack);
        /** 1.20.1's Item.getDefaultAttributeModifiers(EquipmentSlot). */
        Multimap<Attribute, AttributeModifier> universalcraft$getDefaultAttributeModifiers(EquipmentSlot slot);
        /** 1.20.1's Item.getDescriptionId(ItemStack). */
        String universalcraft$getDescriptionId(ItemStack stack);
        /** 1.21.1's Item.getDescriptionId() (final in 26.4). */
        String universalcraft$getDescriptionId();
    }

    /** ItemStack.onItemUseFirst (IForgeItemStack), which asks the item. */
    public interface StackHooks {
        InteractionResult onItemUseFirst(UseOnContext context);
    }

    /** Block's piston hooks (IForgeBlock). */
    public interface BlockHooks {
        @Nullable PushReaction getPistonPushReaction(BlockState state);
        boolean isSlimeBlock(BlockState state);
        boolean isStickyBlock(BlockState state);
        boolean canStickTo(BlockState state, BlockState other);
        /** screens33: fire's odds for this block (IForgeBlock). */
        int getFlammability(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face);
        int getFireSpreadSpeed(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face);
    }

    /** BlockEntity.onLoad (IForgeBlockEntity). */
    public interface BlockEntityHooks {
        void onLoad();
    }

    /** Entity.getPickedResult (IForgeEntity). */
    public interface EntityHooks {
        ItemStack getPickedResult(HitResult target);
    }

    /** Forge's queue of block entities loaded with their chunk, which get onLoad at the level's next block entity tick. */
    public interface FreshBlockEntities {
        void universalcraft$addFresh(Collection<BlockEntity> blockEntities);
    }

    public static ItemHooks item(Item item) {
        return (ItemHooks) item;
    }

    public static boolean overrides(Item item, String name, Class<?>... parameters) {
        return ForgeItemHooks.overrides(item, name, parameters);
    }

    public static boolean overrides(Block block, String name, Class<?>... parameters) {
        return ForgeItemHooks.overrides(block, name, parameters);
    }

    // ---- Item defaults (Forge's, written against this game) ----

    /** Forge: {@code canRepair && isDamageable(stack)}; the game has no "no repair" flag left, so the stack's damageability. */
    public static boolean defaultRepairable(ItemStack stack) {
        return stack.isDamageableItem();
    }

    /** Forge's ItemStack.onItemUseFirst: the adventure mode check, the item's hook, and the statistic, as for useOn. */
    public static InteractionResult stackUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player != null && !player.getAbilities().mayBuild && !stack.canPlaceOnBlockInAdventureMode(new BlockInWorld(context.getLevel(), pos, false))) {
            return InteractionResult.PASS;
        }
        Item item = stack.getItem();
        InteractionResult result = item(item).onItemUseFirst(stack, context);
        if (player != null && result instanceof InteractionResult.Success success && success.wasItemInteraction()) {
            player.awardStat(Stats.ITEM_USED.get(item));
        }
        return result;
    }

    /** Where Forge's ServerPlayerGameMode asked the stack first; PASS lets the game go on. */
    public static InteractionResult useFirst(ItemStack stack, UseOnContext context) {
        if (stack.isEmpty() || !overrides(stack.getItem(), "onItemUseFirst", ItemStack.class, UseOnContext.class)) return InteractionResult.PASS;
        return ((StackHooks) (Object) stack).onItemUseFirst(context);
    }

    /** Forge's ForgeHooks.getDefaultCreatorModId: the item's namespace, or for the game's books and potions their content's. */
    public static @Nullable String defaultCreatorModId(ItemStack stack) {
        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String mod = id.getNamespace();
        if (!"minecraft".equals(mod)) return mod;
        if (item == Items.ENCHANTED_BOOK) {
            ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            if (stored.size() == 1) {
                String name = stored.keySet().iterator().next().getRegisteredName();
                int colon = name.indexOf(':');
                if (colon > 0) return name.substring(0, colon);
            }
        } else if (stack.has(DataComponents.POTION_CONTENTS)) {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            if (contents != null && contents.potion().isPresent()) {
                ResourceLocation potion = BuiltInRegistries.POTION.getKey(contents.potion().get().value());
                if (potion != null) return potion.getNamespace();
            }
        }
        return mod;
    }

    /** 1.20.1's default getDefaultAttributeModifiers: here the item's own attribute modifiers for that slot. */
    public static Multimap<Attribute, AttributeModifier> defaultModifiers(Item item, EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> out = LinkedHashMultimap.create();
        item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .forEach(slot, (attribute, modifier) -> out.put(attribute.value(), modifier));
        return out;
    }

    /**
     * Whether the stack's attribute modifiers come from Forge's getAttributeModifiers: its item's class overrides it
     * (or 1.20.1's getDefaultAttributeModifiers), and the stack has no modifiers of its own (Forge read its
     * AttributeModifiers tag first).
     */
    public static boolean forgeModifiers(ItemStack stack) {
        Item item = stack.getItem();
        if (!overrides(item, "getAttributeModifiers", EquipmentSlot.class, ItemStack.class)
                && !overrides(item, "universalcraft$getDefaultAttributeModifiers", EquipmentSlot.class)) return false;
        return Objects.equals(stack.get(DataComponents.ATTRIBUTE_MODIFIERS), item.components().get(DataComponents.ATTRIBUTE_MODIFIERS));
    }

    @SuppressWarnings("unchecked")
    private static Holder<Attribute> attribute(Object key) {
        if (key instanceof Holder<?> holder) return (Holder<Attribute>) holder;
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder((Attribute) key);
    }

    /** ItemStack.forEachModifier(slot) for such a stack: the item's answer. */
    public static void eachModifier(ItemStack stack, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
        Multimap<?, AttributeModifier> modifiers = item(stack.getItem()).getAttributeModifiers(slot, stack);
        if (modifiers == null) return;
        for (Map.Entry<?, AttributeModifier> e : modifiers.entries()) consumer.accept(attribute(e.getKey()), e.getValue());
    }

    /** ItemStack.forEachModifier(group), as the tooltip asks it: each slot that the group stands for alone, as Forge listed them by slot. */
    public static void eachModifier(ItemStack stack, EquipmentSlotGroup group, TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (EquipmentSlotGroup.bySlot(slot) != group) continue;
            eachModifier(stack, slot, (attribute, modifier) -> consumer.accept(attribute, modifier, ItemAttributeModifiers.Display.attributeModifiers()));
        }
    }

    // ---- Block defaults ----

    /** Forge's IForgeBlock.isStickyBlock default. */
    public static boolean defaultSticky(BlockState state) {
        return state.getBlock() == Blocks.SLIME_BLOCK || state.getBlock() == Blocks.HONEY_BLOCK;
    }

    /** Forge's IForgeBlock.canStickTo default: honey and slime do not stick to each other; anything sticks to a sticky block. */
    public static boolean defaultCanStickTo(BlockState state, BlockState other) {
        if (state.getBlock() == Blocks.HONEY_BLOCK && other.getBlock() == Blocks.SLIME_BLOCK) return false;
        if (state.getBlock() == Blocks.SLIME_BLOCK && other.getBlock() == Blocks.HONEY_BLOCK) return false;
        return block(state).isStickyBlock(state) || block(other).isStickyBlock(other);
    }

    public static BlockHooks block(BlockState state) {
        return (BlockHooks) state.getBlock();
    }

    /** Whether Forge's piston path decides for these blocks: one of them overrides a sticky hook. */
    public static boolean stickyOverridden(BlockState state) {
        Block b = state.getBlock();
        return overrides(b, "isStickyBlock", BlockState.class) || overrides(b, "canStickTo", BlockState.class, BlockState.class);
    }

    /** PistonStructureResolver's sticky test for a block that overrides Forge's hook. */
    public static boolean sticky(BlockState state) {
        return block(state).isStickyBlock(state);
    }

    /** PistonStructureResolver.canStickToEachOther as Forge wrote it. */
    public static boolean stick(BlockState a, BlockState b) {
        return block(a).canStickTo(a, b) && block(b).canStickTo(b, a);
    }

    /** A moving piston block's "is it slime" test, Forge's isSlimeBlock for a block that overrides it. */
    public static boolean isSlime(BlockState state, Object asked, boolean vanilla) {
        if (asked != Blocks.SLIME_BLOCK || !overrides(state.getBlock(), "isSlimeBlock", BlockState.class)) return vanilla;
        return block(state).isSlimeBlock(state);
    }

    // ---- Block entities ----

    public static boolean overridesOnLoad(BlockEntity be) {
        return ForgeItemHooks.overrides(be.getClass(), BlockEntity.class, "onLoad");
    }

    public static void onLoad(BlockEntity be) {
        if (overridesOnLoad(be)) ((BlockEntityHooks) be).onLoad();
    }

    // ---- Entities ----

    public static boolean overridesPickedResult(Class<?> type) {
        return ForgeItemHooks.overrides(type, net.minecraft.world.entity.Entity.class, "getPickedResult", HitResult.class);
    }

    // ---- Equipment answers ----

    public static boolean enderMask(Player player, EnderMan enderman) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return !head.isEmpty() && overrides(head.getItem(), "isEnderMask", ItemStack.class, Player.class, EnderMan.class)
                && item(head.getItem()).isEnderMask(head, player, enderman);
    }

    public static boolean powderSnowBoots(LivingEntity entity) {
        ItemStack feet = entity.getItemBySlot(EquipmentSlot.FEET);
        return !feet.isEmpty() && overrides(feet.getItem(), "canWalkOnPowderedSnow", ItemStack.class, LivingEntity.class)
                && item(feet.getItem()).canWalkOnPowderedSnow(feet, entity);
    }

    public static boolean piglinNeutral(LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty() && overrides(stack.getItem(), "makesPiglinsNeutral", ItemStack.class, LivingEntity.class)
                    && item(stack.getItem()).makesPiglinsNeutral(stack, entity)) return true;
        }
        return false;
    }

    public static @Nullable EquipmentSlot equipmentSlot(ItemStack stack) {
        if (stack.isEmpty() || !overrides(stack.getItem(), "getEquipmentSlot", ItemStack.class)) return null;
        return item(stack.getItem()).getEquipmentSlot(stack);
    }

    /** Forge's isRepairable for an item that overrides it; true otherwise (the game's own checks then decide). */
    public static boolean repairable(ItemStack stack) {
        return stack.isEmpty() || !overrides(stack.getItem(), "isRepairable", ItemStack.class) || item(stack.getItem()).isRepairable(stack);
    }

    /** False only if the item overrides isBookEnchantable and refuses this enchanted book. */
    public static boolean bookEnchantable(ItemStack stack, ItemStack book) {
        if (stack.isEmpty() || book.getItem() != Items.ENCHANTED_BOOK || book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()) return true;
        return !overrides(stack.getItem(), "isBookEnchantable", ItemStack.class, ItemStack.class) || item(stack.getItem()).isBookEnchantable(stack, book);
    }

    public static boolean overridesEnchantingTable(ItemStack stack) {
        return overrides(stack.getItem(), "canApplyAtEnchantingTable", ItemStack.class, Enchantment.class);
    }

    /** 1.20.1/1.21.1's Item.getDescriptionId(ItemStack) or Item.getDescriptionId() for an item whose class overrides it, else null. */
    public static @Nullable String descriptionId(Item item, ItemStack stack) {
        if (overrides(item, "universalcraft$getDescriptionId", ItemStack.class)) return item(item).universalcraft$getDescriptionId(stack);
        if (overrides(item, "universalcraft$getDescriptionId")) return item(item).universalcraft$getDescriptionId();
        return null;
    }
}
