package dev.universalcraft.shim;

import dev.universalcraft.world.OldItem;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.level.Level;

/** Items and what the game asks them. */
public final class WorldItems {
    private WorldItems() {}

    // Tooltips were a list up to 1.21.4 and are handed over line by line since

    /** The list an old item adds its lines to. It starts empty: the lines before it cannot be seen or changed any more. */
    public static List<Component> lines(Consumer<Component> out) {
        return new AbstractList<>() {
            private final List<Component> own = new ArrayList<>();
            @Override public Component get(int i) { return own.get(i); }
            @Override public int size() { return own.size(); }
            @Override public void add(int i, Component line) {
                own.add(i, line);
                out.accept(line);
            }
            @Override public Component set(int i, Component line) { throw new UnsupportedOperationException("The line was already shown"); }
        };
    }

    public static Consumer<Component> adder(List<Component> lines) { return lines::add; }
    public static TooltipDisplay display() { return TooltipDisplay.DEFAULT; }
    public static Item.TooltipContext context(Level level) { return Item.TooltipContext.of(level); }
    public static Item.TooltipContext anyContext() { return Item.TooltipContext.of(WorldRegistries.current()); }

    /** The level a tooltip of 1.20.1 was given, null where there is none. */
    public static Level tooltipLevel(Item.TooltipContext context) {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? WorldClient.level() : null;
    }

    public static List<Component> tooltip(ItemStack stack, Player player, TooltipFlag flag) {
        return stack.getTooltipLines(player == null ? anyContext() : Item.TooltipContext.of(player.level()), player, flag);
    }

    // Ticking in an inventory

    /** Whether an item has the old method at all, so that others cost nothing. */
    private static final ClassValue<Boolean> TICKS = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("universalcraft$inventoryTick", ItemStack.class, Level.class, Entity.class, int.class, boolean.class).getDeclaringClass() != Item.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    public static void tick(ItemStack stack, Level level, Entity holder, EquipmentSlot slot) {
        if (stack.isEmpty() || !TICKS.get(stack.getItem().getClass()) || !(holder instanceof Player player)) return;
        Inventory inventory = player.getInventory();
        // The number was that within the main, armour or offhand part, and only the main part knew the selected one.
        int index = 0;
        if (slot != null && slot != EquipmentSlot.MAINHAND) {
            index = slot.getIndex();
        } else {
            List<ItemStack> items = inventory.getNonEquipmentItems();
            for (int i = 0; i < items.size(); i++) if (items.get(i) == stack) index = i;
        }
        ((OldItem) stack.getItem()).universalcraft$inventoryTick(stack, level, holder, index, inventory.getSelectedSlot() == index);
    }

    public static void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        stack.inventoryTick(level, holder, selected ? EquipmentSlot.MAINHAND : null);
    }

    /** The super method of Item, which did nothing. The game runs the new one of the item by itself. */
    public static void noInventoryTick(Item item, ItemStack stack, Level level, Entity holder, int slot, boolean selected) {}

    // Use

    /** Up to 1.20.4 the time to use an item did not depend on who uses it; the default never does. */
    public static LivingEntity nobody() { return null; }
    public static int useDuration(ItemStack stack) { return stack.getUseDuration(null); }
    public static ItemStack crafted(ItemStack stack) { return stack; }
    public static Level levelOf(Player player) { return player.level(); }
    public static void onCraftedBy(ItemStack stack, Level level, Player player, int count) { stack.onCraftedBy(player, count); }

    /** The third argument told of the break; the game now does that itself. */
    public static void hurtAndBreak(ItemStack stack, int amount, LivingEntity holder, Consumer<LivingEntity> onBreak) {
        if (!(holder.level() instanceof ServerLevel level)) return;
        ServerPlayer player = holder instanceof ServerPlayer p ? p : null;
        if (player != null && player.hasInfiniteMaterials()) return;
        stack.hurtAndBreak(amount, level, player, item -> onBreak.accept(holder));
    }

    public static boolean isOnCooldown(ItemCooldowns c, Item item) { return c.isOnCooldown(new ItemStack(item)); }
    public static float cooldownPercent(ItemCooldowns c, Item item, float part) { return c.getCooldownPercent(new ItemStack(item), part); }
    public static void addCooldown(ItemCooldowns c, Item item, int ticks) { c.addCooldown(new ItemStack(item), ticks); }
    public static void removeCooldown(ItemCooldowns c, Item item) { c.removeCooldown(c.getCooldownGroup(new ItemStack(item))); }

    // What an item is

    public static ItemStack mainHand(Player player) { return player.getMainHandItem(); }
    public static Player asPlayer(LivingEntity e) { return e instanceof Player p ? p : null; }
    public static Component description(Item item) { return item.getName(); }
    public static String stackDescriptionId(ItemStack stack) { return stack.getItem().getDescriptionId(); }
    public static boolean hasRemainder(Item item) { return !item.getCraftingRemainder().isEmpty(); }
    public static Item remainder(Item item) {
        ItemStack left = item.getCraftingRemainder();
        return left.isEmpty() ? null : left.getItem();
    }
    public static int maxStackSize(Item item) { return item.getDefaultMaxStackSize(); }
    public static int maxDamage(Item item) { return item.components().getOrDefault(DataComponents.MAX_DAMAGE, 0); }
    public static boolean canBeDepleted(Item item) { return maxDamage(item) > 0; }
    public static int enchantmentValue(Item item) {
        return ((S33ItemAnswers) item).universalcraft$enchantmentValue();
    }

    // Food

    public static int nutrition(FoodProperties f) { return f.nutrition(); }
    /** Of 1.20.1: a factor on the nutrition, where the saturation itself is kept now. */
    public static float saturationModifier(FoodProperties f) { return f.nutrition() == 0 ? 0 : f.saturation() / (f.nutrition() * 2F); }
    public static boolean alwaysEdible(FoodProperties f) { return f.canAlwaysEat(); }

    public static int mapId(ItemStack stack) {
        net.minecraft.world.level.saveddata.maps.MapId id = stack.get(DataComponents.MAP_ID);
        return id == null ? -1 : id.id();
    }
    /** Null for a map without a number. */
    public static Integer mapIdOrNull(ItemStack stack) {
        net.minecraft.world.level.saveddata.maps.MapId id = stack.get(DataComponents.MAP_ID);
        return id == null ? null : id.id();
    }
}
