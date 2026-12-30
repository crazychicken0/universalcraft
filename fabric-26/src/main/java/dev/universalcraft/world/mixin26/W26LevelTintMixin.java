package dev.universalcraft.world.mixin26;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** Level was a BlockAndTintGetter on 1.21.1; in 26.4 that interface moved to client code. */
@Mixin(Level.class)
public abstract class W26LevelTintMixin implements BlockAndTintGetter {
    @Override
    public CardinalLighting cardinalLighting() {
        return CardinalLighting.DEFAULT;
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        Level level = (Level) (Object) this;
        return resolver.getColor(level.getBiome(pos).value(), pos.getX(), pos.getZ());
    }
}
