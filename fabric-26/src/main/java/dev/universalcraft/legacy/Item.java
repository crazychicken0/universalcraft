package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.registries.IForgeRegistryEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** An item as 1.12.2 knew it. A mod's own gets a game item when it is registered; the game's are wrapped on demand. */
public class Item extends IForgeRegistryEntry.Impl<Item> {
    private static final Map<net.minecraft.world.item.Item, Item> WRAPPED = new HashMap<>();

    public static final Random field_77697_d = new Random();
    /** What of the game's own 1.12.2 counted as food, with the hunger it filled; fish is one of the flattened items. */
    private static final Map<String, Integer> FOODS = Map.ofEntries(Map.entry("apple", 4), Map.entry("mushroom_stew", 6),
            Map.entry("bread", 5), Map.entry("porkchop", 3), Map.entry("cooked_porkchop", 8), Map.entry("golden_apple", 4),
            Map.entry("enchanted_golden_apple", 4), Map.entry("cookie", 2), Map.entry("melon_slice", 2), Map.entry("beef", 3),
            Map.entry("cooked_beef", 8), Map.entry("chicken", 2), Map.entry("cooked_chicken", 6), Map.entry("rotten_flesh", 4),
            Map.entry("spider_eye", 2), Map.entry("carrot", 3), Map.entry("golden_carrot", 6), Map.entry("potato", 1),
            Map.entry("baked_potato", 5), Map.entry("poisonous_potato", 2), Map.entry("pumpkin_pie", 8), Map.entry("rabbit", 3),
            Map.entry("cooked_rabbit", 5), Map.entry("rabbit_stew", 10), Map.entry("mutton", 2), Map.entry("cooked_mutton", 6),
            Map.entry("chorus_fruit", 4), Map.entry("beetroot", 1), Map.entry("beetroot_soup", 6));
    public static final RegistryNamespaced<net.minecraft.world.item.Item, Item> field_150901_e =
            new RegistryNamespaced<>(BuiltInRegistries.ITEM, Item::of, Item::getRegistryName);

    public enum ToolMaterial {
        WOOD, STONE, IRON, DIAMOND, GOLD
    }

    /** The game's item this one stands for; null until a mod's item is registered. */
    public net.minecraft.world.item.Item peer;
    public int maxStackSize = 64;
    public int maxDamage;
    public boolean hasSubtypes;
    public String unlocalizedName = "";
    public CreativeTabs tab;
    public Item container;

    public Item() {
    }

    public static Item of(net.minecraft.world.item.Item item) {
        if (item instanceof ItemPeer p) return p.old();
        Item split = ItemFlattened.shared(item);
        if (split != null) return split;
        return WRAPPED.computeIfAbsent(item, i -> {
            Item old = i instanceof net.minecraft.world.item.BlockItem b ? new ItemBlock(Block.of(b.getBlock())) : kind(i);
            old.peer = i;
            old.maxStackSize = i.getDefaultMaxStackSize();
            return old;
        });
    }

    /** The old class of one of the game's items, where mods hold it by that class. */
    private static Item kind(net.minecraft.world.item.Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).getPath();
        // told by name: the game binds an item's food data only once its data packs are loaded
        int heal = FOODS.getOrDefault(id, 0);
        if (heal > 0) return new ItemFood(heal, false);
        if (id.equals("bow")) return new ItemBow();
        if (id.equals("fishing_rod")) return new ItemFishingRod();
        if (id.equals("shears")) return new ItemShears();
        if (id.equals("potion")) return new ItemPotion();
        if (id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings") || id.endsWith("_boots")) return new ItemArmor();
        return new Item();
    }

    public static Item func_150898_a(Block block) {
        net.minecraft.world.item.Item item = block.peer.asItem();
        return item == net.minecraft.world.item.Items.AIR ? null : of(item);
    }

    public static int func_150891_b(Item item) {
        return item == null || item.peer == null ? 0 : BuiltInRegistries.ITEM.getId(item.peer);
    }

    @Override
    public Identifier getRegistryName() {
        Identifier own = super.getRegistryName();
        return own != null || peer == null ? own : BuiltInRegistries.ITEM.getKey(peer);
    }

    public Item func_77655_b(String name) {
        unlocalizedName = name;
        return this;
    }

    public String func_77658_a() {
        return "item." + unlocalizedName;
    }

    public String func_77667_c(ItemStack stack) {
        return func_77658_a();
    }

    public String func_77653_i(ItemStack stack) {
        return net.minecraft.network.chat.Component.translatable(func_77667_c(stack) + ".name").getString();
    }

    public Item func_77637_a(CreativeTabs tab) {
        this.tab = tab;
        return this;
    }

    public Item func_111206_d(String texture) {
        return this;
    }

    public Item func_77625_d(int size) {
        maxStackSize = size;
        return this;
    }

    public Item func_77656_e(int damage) {
        maxDamage = damage;
        return this;
    }

    public Item func_77627_a(boolean subtypes) {
        hasSubtypes = subtypes;
        return this;
    }

    public Item func_77642_a(Item left) {
        container = left;
        return this;
    }

    public Item func_77668_q() {
        return container;
    }

    public boolean func_77634_r() {
        return container != null;
    }

    public ItemStack getContainerItem(ItemStack stack) {
        return container == null ? ItemStack.EMPTY : new ItemStack(container.peer);
    }

    public boolean func_77645_m() {
        return maxDamage > 0;
    }

    public int func_77647_b(int damage) {
        return 0;
    }

    public boolean func_194125_a(CreativeTabs tab) {
        return tab == this.tab;
    }

    public void func_150895_a(CreativeTabs tab, NonNullList<ItemStack> list) {
        if (func_194125_a(tab) && peer != null) list.add(new ItemStack(peer));
    }

    public InteractionResult func_180614_a(Player player, Level world, BlockPos pos, InteractionHand hand, Direction side, float x, float y, float z) {
        return InteractionResult.PASS;
    }

    public ActionResult<ItemStack> func_77659_a(Level world, Player player, InteractionHand hand) {
        return new ActionResult<>(InteractionResult.PASS, player.getItemInHand(hand));
    }

    public void func_77624_a(ItemStack stack, Level world, List<String> lines, Object flag) {
    }

    public boolean func_77636_d(ItemStack stack) {
        return false;
    }

    public boolean func_77651_p() {
        return true;
    }

    public ItemStack func_77654_b(ItemStack stack, Level world, LivingEntity user) {
        return stack;
    }

    public int func_77626_a(ItemStack stack) {
        return 0;
    }

    public EnumAction func_77661_b(ItemStack stack) {
        return EnumAction.NONE;
    }
}
