package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

/**
 * Stands in for the enum Tiers, removed in 1.21.2, with the numbers and repair materials it had in 1.20.1 and the
 * block tags Forge gave each tier (ForgeHooks.getTagFromVanillaTier). The constants keep their names, so name() and
 * valueOf agree with the old enum; mods refer to them by their intermediary names, which are aliases.
 */
public enum OldTiers implements OldTier {
    WOOD(0, 59, 2.0F, 0.0F, 15, () -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.PLANKS)), forge("needs_wood_tool")),
    STONE(1, 131, 4.0F, 1.0F, 5, () -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.STONE_TOOL_MATERIALS)), BlockTags.NEEDS_STONE_TOOL),
    IRON(2, 250, 6.0F, 2.0F, 14, () -> Ingredient.of(Items.IRON_INGOT), BlockTags.NEEDS_IRON_TOOL),
    DIAMOND(3, 1561, 8.0F, 3.0F, 10, () -> Ingredient.of(Items.DIAMOND), BlockTags.NEEDS_DIAMOND_TOOL),
    GOLD(0, 32, 12.0F, 0.0F, 22, () -> Ingredient.of(Items.GOLD_INGOT), forge("needs_gold_tool")),
    NETHERITE(4, 2031, 9.0F, 4.0F, 15, () -> Ingredient.of(Items.NETHERITE_INGOT), forge("needs_netherite_tool"));

    public static final OldTiers field_8922 = WOOD;
    public static final OldTiers field_8927 = STONE;
    public static final OldTiers field_8923 = IRON;
    public static final OldTiers field_8930 = DIAMOND;
    public static final OldTiers field_8929 = GOLD;
    public static final OldTiers field_22033 = NETHERITE;

    private final int level, uses, enchantmentValue;
    private final float speed, damage;
    private final Supplier<Ingredient> repair;
    private final TagKey<Block> tag;
    /** Made when first asked for, as the old LazyLoadedValue did; item tags are not bound before then. */
    private Ingredient repairIngredient;

    OldTiers(int level, int uses, float speed, float damage, int enchantmentValue, Supplier<Ingredient> repair, TagKey<Block> tag) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.damage = damage;
        this.enchantmentValue = enchantmentValue;
        this.repair = repair;
        this.tag = tag;
    }

    private static TagKey<Block> forge(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("forge", path));
    }

    @Override public int method_8025() { return uses; }
    @Override public float method_8027() { return speed; }
    @Override public float method_8028() { return damage; }
    @Override public int method_8024() { return level; }
    @Override public int method_8026() { return enchantmentValue; }

    @Override
    public Ingredient method_8023() {
        if (repairIngredient == null) repairIngredient = repair.get();
        return repairIngredient;
    }

    @Override
    public TagKey<Block> getTag() {
        return tag;
    }
}
