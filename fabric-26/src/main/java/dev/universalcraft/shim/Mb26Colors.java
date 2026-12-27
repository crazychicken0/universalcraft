package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;

/**
 * members26: since 26.3 the sixteen coloured variants of a block or item are one ColorCollection field (Blocks.WOOL)
 * instead of sixteen fields (Blocks.WHITE_WOOL). Field rules (members26-26.rules) read the old field as the collection's
 * entry for that colour: the same registered object.
 */
public final class Mb26Colors {
    private Mb26Colors() {
    }

    public static Block whiteBlock(ColorCollection<Block> c) {
        return c.white();
    }

    public static Item whiteItem(ColorCollection<Item> c) {
        return c.white();
    }

    public static Block orangeBlock(ColorCollection<Block> c) {
        return c.orange();
    }

    public static Item orangeItem(ColorCollection<Item> c) {
        return c.orange();
    }

    public static Block magentaBlock(ColorCollection<Block> c) {
        return c.magenta();
    }

    public static Item magentaItem(ColorCollection<Item> c) {
        return c.magenta();
    }

    public static Block lightBlueBlock(ColorCollection<Block> c) {
        return c.lightBlue();
    }

    public static Item lightBlueItem(ColorCollection<Item> c) {
        return c.lightBlue();
    }

    public static Block yellowBlock(ColorCollection<Block> c) {
        return c.yellow();
    }

    public static Item yellowItem(ColorCollection<Item> c) {
        return c.yellow();
    }

    public static Block limeBlock(ColorCollection<Block> c) {
        return c.lime();
    }

    public static Item limeItem(ColorCollection<Item> c) {
        return c.lime();
    }

    public static Block pinkBlock(ColorCollection<Block> c) {
        return c.pink();
    }

    public static Item pinkItem(ColorCollection<Item> c) {
        return c.pink();
    }

    public static Block grayBlock(ColorCollection<Block> c) {
        return c.gray();
    }

    public static Item grayItem(ColorCollection<Item> c) {
        return c.gray();
    }

    public static Block lightGrayBlock(ColorCollection<Block> c) {
        return c.lightGray();
    }

    public static Item lightGrayItem(ColorCollection<Item> c) {
        return c.lightGray();
    }

    public static Block cyanBlock(ColorCollection<Block> c) {
        return c.cyan();
    }

    public static Item cyanItem(ColorCollection<Item> c) {
        return c.cyan();
    }

    public static Block purpleBlock(ColorCollection<Block> c) {
        return c.purple();
    }

    public static Item purpleItem(ColorCollection<Item> c) {
        return c.purple();
    }

    public static Block blueBlock(ColorCollection<Block> c) {
        return c.blue();
    }

    public static Item blueItem(ColorCollection<Item> c) {
        return c.blue();
    }

    public static Block brownBlock(ColorCollection<Block> c) {
        return c.brown();
    }

    public static Item brownItem(ColorCollection<Item> c) {
        return c.brown();
    }

    public static Block greenBlock(ColorCollection<Block> c) {
        return c.green();
    }

    public static Item greenItem(ColorCollection<Item> c) {
        return c.green();
    }

    public static Block redBlock(ColorCollection<Block> c) {
        return c.red();
    }

    public static Item redItem(ColorCollection<Item> c) {
        return c.red();
    }

    public static Block blackBlock(ColorCollection<Block> c) {
        return c.black();
    }

    public static Item blackItem(ColorCollection<Item> c) {
        return c.black();
    }
}
