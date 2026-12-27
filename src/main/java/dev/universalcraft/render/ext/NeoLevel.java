package dev.universalcraft.render.ext;

import net.neoforged.neoforge.model.data.ModelDataManager;

/** NeoForge's addition to Level: the model data manager, which only a client level has (see ClientLevelModelDataMixin). */
public interface NeoLevel {
    default ModelDataManager getModelDataManager() {
        return null;
    }
}