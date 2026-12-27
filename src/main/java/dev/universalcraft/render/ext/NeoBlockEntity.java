package dev.universalcraft.render.ext;

import net.neoforged.neoforge.model.data.ModelData;

/** NeoForge's addition to BlockEntity that its block's model reads; none by default. A mixin adds it to every block entity. */
public interface NeoBlockEntity {
    default ModelData getModelData() {
        return ModelData.EMPTY;
    }
}