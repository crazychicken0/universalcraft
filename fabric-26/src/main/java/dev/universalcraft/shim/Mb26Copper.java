package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopperCollection;

/**
 * members26: since 26.3 the eight weathering stages of a copper block or item (unwaxed and waxed) are one
 * WeatheringCopperCollection field (Blocks.CUT_COPPER) instead of eight fields (Blocks.EXPOSED_CUT_COPPER,
 * Blocks.WAXED_CUT_COPPER...). Field rules (members26-26.rules) read the old field as the collection's entry.
 */
public final class Mb26Copper {
    private Mb26Copper() {
    }

    public static Block weatheringUnaffectedBlock(WeatheringCopperCollection<Block> c) {
        return c.weathering().unaffected();
    }

    public static Item weatheringUnaffectedItem(WeatheringCopperCollection<Item> c) {
        return c.weathering().unaffected();
    }

    public static Block weatheringExposedBlock(WeatheringCopperCollection<Block> c) {
        return c.weathering().exposed();
    }

    public static Item weatheringExposedItem(WeatheringCopperCollection<Item> c) {
        return c.weathering().exposed();
    }

    public static Block weatheringWeatheredBlock(WeatheringCopperCollection<Block> c) {
        return c.weathering().weathered();
    }

    public static Item weatheringWeatheredItem(WeatheringCopperCollection<Item> c) {
        return c.weathering().weathered();
    }

    public static Block weatheringOxidizedBlock(WeatheringCopperCollection<Block> c) {
        return c.weathering().oxidized();
    }

    public static Item weatheringOxidizedItem(WeatheringCopperCollection<Item> c) {
        return c.weathering().oxidized();
    }

    public static Block waxedUnaffectedBlock(WeatheringCopperCollection<Block> c) {
        return c.waxed().unaffected();
    }

    public static Item waxedUnaffectedItem(WeatheringCopperCollection<Item> c) {
        return c.waxed().unaffected();
    }

    public static Block waxedExposedBlock(WeatheringCopperCollection<Block> c) {
        return c.waxed().exposed();
    }

    public static Item waxedExposedItem(WeatheringCopperCollection<Item> c) {
        return c.waxed().exposed();
    }

    public static Block waxedWeatheredBlock(WeatheringCopperCollection<Block> c) {
        return c.waxed().weathered();
    }

    public static Item waxedWeatheredItem(WeatheringCopperCollection<Item> c) {
        return c.waxed().weathered();
    }

    public static Block waxedOxidizedBlock(WeatheringCopperCollection<Block> c) {
        return c.waxed().oxidized();
    }

    public static Item waxedOxidizedItem(WeatheringCopperCollection<Item> c) {
        return c.waxed().oxidized();
    }
}
