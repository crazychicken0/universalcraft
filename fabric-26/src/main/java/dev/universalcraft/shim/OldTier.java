package dev.universalcraft.shim;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Stands in for the interface Tier, removed in 1.21.2 (tools now take a ToolMaterial record and their parts as data
 * components). The copy for 26.4, where the members keep the names they had in 1.20.1; getTag is the one Forge added.
 */
public interface OldTier {
    int getUses();
    float getSpeed();
    float getAttackDamageBonus();
    /** getLevel; Forge sorts tiers with TierSortingRegistry instead, but still reads it for unsorted ones. */
    int getLevel();
    int getEnchantmentValue();
    Ingredient getRepairIngredient();

    /** The level, under one name on every target, for UniversalCraft's own classes. */
    default int universalcraft$level() {
        return getLevel();
    }

    /** Forge: the blocks that need at least this tier, used by TierSortingRegistry. */
    @Nullable
    default TagKey<Block> getTag() {
        return null;
    }
}
