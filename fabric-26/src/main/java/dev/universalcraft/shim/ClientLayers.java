package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.function.Supplier;

/** The copy for 26.4, with Fabric API's ModelLayerRegistry (see the base module's copy). */
public final class ClientLayers {
    private ClientLayers() {
    }

    public static void registerModelLayer(ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
        ModelLayerRegistry.registerModelLayer(layer, supplier::get);
    }
}
