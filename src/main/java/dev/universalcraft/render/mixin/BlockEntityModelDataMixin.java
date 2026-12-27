package dev.universalcraft.render.mixin;

import dev.universalcraft.render.ext.NeoBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockEntity.class)
abstract class BlockEntityModelDataMixin implements NeoBlockEntity {
}