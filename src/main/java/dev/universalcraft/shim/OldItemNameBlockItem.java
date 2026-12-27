package dev.universalcraft.shim;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** ItemNameBlockItem, removed from the game: a block item named as an item, as seeds are. */
public class OldItemNameBlockItem extends BlockItem {
    public OldItemNameBlockItem(Block block, Item.Properties properties) {
        super(block, dev.universalcraft.forge.ForgeRegistration.itemNamed(properties.useItemDescriptionPrefix()));
    }
}