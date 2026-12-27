package dev.universalcraft.render.mixin.client;

import dev.universalcraft.render.ext.NeoBlockModelPart;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockModelPart.class)
interface BlockModelPartMixin extends NeoBlockModelPart {
}