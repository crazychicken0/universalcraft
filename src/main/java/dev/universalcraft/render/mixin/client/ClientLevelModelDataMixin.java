package dev.universalcraft.render.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.neoforge.model.data.ModelDataManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A client level has a model data manager, as in NeoForge. */
@Mixin(ClientLevel.class)
abstract class ClientLevelModelDataMixin {
    @Unique
    private ModelDataManager universalcraft$modelData;

    public ModelDataManager getModelDataManager() {
        if (universalcraft$modelData == null) universalcraft$modelData = new ModelDataManager((ClientLevel) (Object) this);
        return universalcraft$modelData;
    }
}