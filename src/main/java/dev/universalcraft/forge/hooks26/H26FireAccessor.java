package dev.universalcraft.forge.hooks26;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** screens33: the game's own fire odds, which Forge's defaults of getFlammability and getFireSpreadSpeed read. */
@Mixin(FireBlock.class)
public interface H26FireAccessor {
    @Accessor("burnOdds")
    Object2IntMap<Block> universalcraft$burnOdds();

    @Accessor("igniteOdds")
    Object2IntMap<Block> universalcraft$igniteOdds();
}