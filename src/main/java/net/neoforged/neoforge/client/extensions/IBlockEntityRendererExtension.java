package net.neoforged.neoforge.client.extensions;

import dev.universalcraft.neo.NeoClientHooks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Added to every block entity renderer by a mixin, for mods to call. The game itself does not ask, so a mod overriding
 * this is refused by the converter.
 */
public interface IBlockEntityRendererExtension<T extends BlockEntity> {
    default AABB getRenderBoundingBox(T blockEntity) {
        return NeoClientHooks.renderBox(this, blockEntity);
    }
}
