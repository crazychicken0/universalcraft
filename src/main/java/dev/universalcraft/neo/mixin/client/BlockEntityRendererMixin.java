package dev.universalcraft.neo.mixin.client;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.extensions.IBlockEntityRendererExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Gives every block entity renderer NeoForge's bounding box method, which mods call. */
@Mixin(BlockEntityRenderer.class)
interface BlockEntityRendererMixin extends IBlockEntityRendererExtension<BlockEntity> {
}
