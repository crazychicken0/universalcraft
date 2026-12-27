package dev.universalcraft.shim;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Stands in for the interface Tier, removed in 1.21.2 (tools now take a ToolMaterial record and their parts as data
 * components). The members have the names mods refer to them by; getTag is the one Forge added.
 */
public interface OldTier {
    /** getUses */
    int method_8025();
    /** getSpeed */
    float method_8027();
    /** getAttackDamageBonus */
    float method_8028();
    /** getLevel; Forge sorts tiers with TierSortingRegistry instead, but still reads it for unsorted ones. */
    int method_8024();
    /** getEnchantmentValue */
    int method_8026();
    /** getRepairIngredient */
    Ingredient method_8023();

    /** The level, under one name on every target, for UniversalCraft's own classes. */
    default int universalcraft$level() {
        return method_8024();
    }

    /** Forge: the blocks that need at least this tier, used by TierSortingRegistry. */
    @Nullable
    default TagKey<Block> getTag() {
        return null;
    }
}
