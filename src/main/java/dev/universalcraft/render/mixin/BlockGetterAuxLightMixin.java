package dev.universalcraft.render.mixin;

import dev.universalcraft.render.ext.NeoBlockGetter;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockGetter.class)
interface BlockGetterAuxLightMixin extends NeoBlockGetter {
}