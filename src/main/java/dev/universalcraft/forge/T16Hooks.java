package dev.universalcraft.forge;

import dev.universalcraft.shim.WorldRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * tinkers16: Forge's enchantment, elytra and arrow hooks (IForgeItem.getEnchantmentLevel / getAllEnchantments /
 * canElytraFly / elytraFlightTick, ArrowItem.isInfinite), which mixins in {@code dev.universalcraft.forge.mixin16} add
 * to the game with Forge's defaults and ask where Forge's patched game asked them. The game is steered through a hook
 * only when the item's class overrides it, so every other item keeps the game's own answer.
 */
public final class T16Hooks {
    private T16Hooks() { }

    /** Item's hooks (IForgeItem). */
    public interface ItemHooks {
        int getEnchantmentLevel(ItemStack stack, Enchantment enchantment);
        Map<Enchantment, Integer> getAllEnchantments(ItemStack stack);
        boolean canElytraFly(ItemStack stack, LivingEntity entity);
        boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks);
    }

    /** ArrowItem.isInfinite (Forge). */
    public interface ArrowHooks {
        boolean isInfinite(ItemStack stack, ItemStack bow, Player player);
    }

    public static ItemHooks item(Item item) {
        return (ItemHooks) item;
    }

    private static final Class<?>[] LEVEL = {ItemStack.class, Enchantment.class};
    private static final Class<?>[] ALL = {ItemStack.class};
    private static final Class<?>[] FLY = {ItemStack.class, LivingEntity.class};

    // ---- Enchantments

    /** Forge's default getEnchantmentLevel (getTagEnchantmentLevel): the level in the stack's own enchantments. */
    public static int defaultLevel(ItemStack stack, Enchantment enchantment) {
        Holder<Enchantment> h = holder(enchantment);
        return h == null ? 0 : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(h);
    }

    /** Forge's default getAllEnchantments: the stack's own enchantments (not a book's stored ones), as a map. */
    public static Map<Enchantment, Integer> defaultAll(ItemStack stack) {
        Map<Enchantment, Integer> out = new LinkedHashMap<>();
        for (var e : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) out.put(e.getKey().value(), e.getIntValue());
        return out;
    }

    public static boolean overridesLevel(ItemStack stack) {
        return !stack.isEmpty() && H26Hooks.overrides(stack.getItem(), "getEnchantmentLevel", LEVEL);
    }

    public static boolean overridesAll(ItemStack stack) {
        return !stack.isEmpty() && H26Hooks.overrides(stack.getItem(), "getAllEnchantments", ALL);
    }

    /** EnchantmentHelper.getItemEnchantmentLevel as Forge had it: the item's getEnchantmentLevel. */
    public static int level(Holder<Enchantment> enchantment, ItemStack stack) {
        return item(stack.getItem()).getEnchantmentLevel(stack, enchantment.value());
    }

    /**
     * The enchantments the game iterates for a stack (EnchantmentHelper.runIterationOnItem, the item predicate's
     * enchantment check): Forge asked getAllEnchantments there. The mod's Enchantment objects become the server's
     * registry holders; levels of zero or less are left out, as the game's own list never holds them.
     */
    public static ItemEnchantments all(ItemStack stack) {
        Map<Enchantment, Integer> map = item(stack.getItem()).getAllEnchantments(stack);
        ItemEnchantments.Mutable out = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        if (map == null) return out.toImmutable();
        for (Map.Entry<Enchantment, Integer> e : map.entrySet()) {
            if (e.getKey() == null || e.getValue() == null || e.getValue() <= 0) continue;
            Holder<Enchantment> h = holder(e.getKey());
            if (h != null) out.set(h, e.getValue());
        }
        return out.toImmutable();
    }

    /** The registry holder of an enchantment object, from the server's (or the client's) registries. */
    public static @Nullable Holder<Enchantment> holder(Enchantment enchantment) {
        if (enchantment == null) return null;
        Registry<Enchantment> all = WorldRegistries.current().lookupOrThrow(Registries.ENCHANTMENT);
        return all.wrapAsHolder(enchantment);
    }

    // ---- Elytra (Forge: LivingEntity.updateFallFlying and Player.tryToStartFallFlying asked the chest item)

    public static boolean overridesElytra(ItemStack stack) {
        return !stack.isEmpty() && H26Hooks.overrides(stack.getItem(), "canElytraFly", FLY);
    }

    /**
     * The chest stack that lets the entity glide by Forge's canElytraFly, when no item the game knows as a glider
     * does: null otherwise. The same conditions as the game's canGlide (not on the ground, not riding, no levitation).
     */
    public static @Nullable ItemStack forgeGlider(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!overridesElytra(chest)) return null;
        if (entity.onGround() || entity.isPassenger() || entity.hasEffect(MobEffects.LEVITATION)) return null;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (LivingEntity.canGlideUsing(entity.getItemBySlot(slot), slot)) return null;
        }
        return item(chest.getItem()).canElytraFly(chest, entity) ? chest : null;
    }

    // ---- Rails (Forge: AbstractMinecart.moveAlongTrack asked the rail onMinecartPass)

    /** BaseRailBlock.onMinecartPass (Forge). */
    public interface RailHooks {
        void onMinecartPass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart);
    }

    /** The rail the cart moves along (as the game finds it: its block, or the rail below) is told, if it overrides the hook. */
    public static void railPass(AbstractMinecart cart, Level level) {
        BlockPos pos = cart.getCurrentBlockPosOrRailBelow();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BaseRailBlock rail)) return;
        if (!H26Hooks.overrides(rail, "onMinecartPass", BlockState.class, Level.class, BlockPos.class, AbstractMinecart.class)) return;
        ((RailHooks) rail).onMinecartPass(state, level, pos, cart);
    }

    // ---- Arrows (Forge: BowItem.releaseUsing asked the arrow isInfinite)

    /** Forge's default ArrowItem.isInfinite: Infinity on the bow, for the plain arrow only. */
    public static boolean defaultInfinite(ArrowItem arrow, ItemStack bow, Player player) {
        if (arrow.getClass() != ArrowItem.class) return false;
        Holder<Enchantment> infinity = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.INFINITY).orElse(null);
        if (infinity == null) return false;
        // getItemEnchantmentLevel as Forge had it (the bow's hook first); its argument type differs on 26.4, so not called.
        int level = overridesLevel(bow) ? level(infinity, bow) : bow.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(infinity);
        return level > 0;
    }

    /**
     * ProjectileWeaponItem.useAmmo's count of ammo to use: for a bow shot by a player with an arrow item that overrides
     * isInfinite, none when it says infinite (the arrow then cannot be picked up, as Forge's creative-only arrow),
     * else the game's count. Forge asked only the bow, not the crossbow.
     */
    public static int ammoUse(ItemStack weapon, ItemStack ammo, LivingEntity shooter, int vanilla) {
        if (!(shooter instanceof Player player) || !(weapon.getItem() instanceof BowItem) || !(ammo.getItem() instanceof ArrowItem arrow)) return vanilla;
        if (!H26Hooks.overrides(arrow, "isInfinite", ItemStack.class, ItemStack.class, Player.class)) return vanilla;
        return ((ArrowHooks) arrow).isInfinite(ammo, weapon, player) ? 0 : vanilla;
    }
}
