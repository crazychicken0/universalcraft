package dev.universalcraft.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.AbstractMinecartRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;

/** Concrete 26.4 renderer factories for old mods that directly instantiated renderer base classes. */
public final class ClientEntities26 {
    private ClientEntities26() { }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static AbstractMinecartRenderer minecartRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer) {
        return new MinecartRenderer(context, layer);
    }
}
