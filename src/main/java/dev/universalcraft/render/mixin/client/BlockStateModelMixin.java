package dev.universalcraft.render.mixin.client;

import dev.universalcraft.render.ext.NeoBlockStateModel;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockStateModel.class)
interface BlockStateModelMixin extends NeoBlockStateModel {
}