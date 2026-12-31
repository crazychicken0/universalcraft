package dev.universalcraft.shim;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;

public final class NeoToolRuleTestShim {
    private NeoToolRuleTestShim() {}

    public static Tool.Rule replacement(TagKey<Block> blocks, float speed) {
        return null;
    }
}
