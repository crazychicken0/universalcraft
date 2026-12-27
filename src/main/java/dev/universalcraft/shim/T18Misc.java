package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** tinkers18: smaller 1.20.1 members (tinkers18.rules). */
public final class T18Misc {
    private T18Misc() {
    }

    /** 1.20.1's TagLoader took a plain function from id to element. */
    public static <T> TagLoader.ElementLookup<T> tagLookup(Function<ResourceLocation, Optional<? extends T>> byId) {
        return (id, required) -> byId.apply(id);
    }

    public static <T> Map<ResourceLocation, List<T>> loadAndBuild(TagLoader<T> loader, ResourceManager resources) {
        return loader.build(loader.load(resources));
    }

    public static String enchantmentId(Enchantment enchantment) {
        return enchantment.description().getContents() instanceof TranslatableContents name
                ? name.getKey() : enchantment.description().getString();
    }

    /** The game's items resist only fire damage, through this component. */
    public static boolean fireResistant(Item item) {
        return item.components().has(DataComponents.DAMAGE_RESISTANT);
    }

    /** 1.20.1 gave the colour as three floats. */
    public static float[] dyeColors(DyeColor dye) {
        int color = dye.getTextureDiffuseColor();
        return new float[] {(color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F};
    }
}
