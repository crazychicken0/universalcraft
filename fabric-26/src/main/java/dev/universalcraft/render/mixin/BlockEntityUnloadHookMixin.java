package dev.universalcraft.render.mixin;

import dev.universalcraft.shim.ChunkUnloadHook;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** The method mods override and call up to; it does nothing of its own. */
@Mixin(BlockEntity.class)
abstract class BlockEntityUnloadHookMixin implements ChunkUnloadHook {
    @Override
    public void onChunkUnloaded() {
    }
}