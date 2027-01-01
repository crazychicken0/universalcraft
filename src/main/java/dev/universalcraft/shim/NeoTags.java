package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** NeoForge common tags that no longer have an API field in the target. */
public final class NeoTags {
    private NeoTags() { }

    public static TagKey<Item> ironNuggets() {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets/iron"));
    }

    public static TagKey<Block> blocksRelocationNotSupported() {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "relocation_not_supported"));
    }

    public static TagKey<Item> foodsDough() {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "foods/dough"));
    }
}
