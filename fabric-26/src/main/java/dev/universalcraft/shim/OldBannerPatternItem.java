package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BannerPattern;

/** 1.20.1's BannerPatternItem: the item is there; a loom does not take patterns from it yet, which is logged once. */
public class OldBannerPatternItem extends Item {
    private static boolean said;
    private final TagKey<BannerPattern> pattern;

    public OldBannerPatternItem(TagKey<BannerPattern> pattern, Item.Properties properties) {
        super(properties);
        this.pattern = pattern;
        if (!said) {
            said = true;
            org.slf4j.LoggerFactory.getLogger("universalcraft").warn("Banner pattern items of mods do not work in the loom yet ({})", Registries.BANNER_PATTERN.identifier());
        }
    }

    public TagKey<BannerPattern> getBannerPattern() {
        return pattern;
    }
}