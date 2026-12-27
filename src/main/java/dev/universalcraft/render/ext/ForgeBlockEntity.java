package dev.universalcraft.render.ext;

import net.minecraftforge.client.model.data.ModelData;

/**
 * Forge 1.20.1's additions to BlockEntity for its block's model (IForgeBlockEntity), which a mixin adds to every block
 * entity (ForgeBlockEntityModelDataMixin). Forge's chunk renderer asked a level's ModelDataManager for the data, which
 * cached what {@link #getModelData} answered and asked again only after {@link #requestModelDataUpdate}. On Fabric the
 * renderer asks every block entity of a section for its render data each time it rebuilds the section, and the mixin
 * answers with {@link #getModelData}; see there.
 */
public interface ForgeBlockEntity {
    /** Forge's default: no data. Block entities whose model reads data override it. */
    default ModelData getModelData() {
        return ModelData.EMPTY;
    }

    /**
     * Forge marked the cached data stale, to be asked for again when the section is next rebuilt; it did not rebuild
     * the section itself (mods send a block update for that). Fabric keeps no cache: every rebuild asks afresh, which
     * is what Forge did after this call. So there is nothing left to mark, and doing nothing gives the same models.
     */
    default void requestModelDataUpdate() {
    }
}
