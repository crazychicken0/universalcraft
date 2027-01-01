package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.function.Supplier;

/**
 * Entity model layers of older mods, registered with Fabric API's model layer registry. The 26.4 copy in the
 * fabric-26 module uses the renamed registry (ModelLayerRegistry); the port does not rename Fabric API classes in
 * the base module's own code.
 */
public final class ClientLayers {
    private ClientLayers() {
    }

    public static void registerModelLayer(ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
        EntityModelLayerRegistry.registerModelLayer(layer, supplier::get);
    }
}
