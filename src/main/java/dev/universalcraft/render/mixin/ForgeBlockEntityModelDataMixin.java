package dev.universalcraft.render.mixin;

import dev.universalcraft.render.ext.ForgeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's model data on every block entity, handed to Fabric's renderer. Fabric API makes BlockEntity a
 * RenderDataBlockEntity whose getRenderData() answers null; this class method takes the place of that default, so when a
 * section is rebuilt Fabric collects a block entity's Forge model data, and a model reads it through
 * getBlockEntityRenderData(pos), as Forge models read theirs from the ModelDataManager. No data stays null, as before,
 * so models of other mods see what they always saw. Without Fabric API nothing calls it.
 */
@Mixin(BlockEntity.class)
abstract class ForgeBlockEntityModelDataMixin implements ForgeBlockEntity {
    public Object getRenderData() {
        ModelData data = getModelData();
        return data == null || data == ModelData.EMPTY ? null : data;
    }
}
