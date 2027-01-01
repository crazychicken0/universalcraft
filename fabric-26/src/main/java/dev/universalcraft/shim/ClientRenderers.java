package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelManager;

/** Where old code got the renderers 26.4 no longer has (rules in client26-26.rules). */
public final class ClientRenderers {
    private ClientRenderers() {}

    /** Minecraft.getItemRenderer() */
    public static ClientItemRenderer itemRenderer(Minecraft minecraft) {
        return ClientItemRenderer.INSTANCE;
    }

    /** EntityRendererProvider.Context.getItemRenderer() */
    public static ClientItemRenderer contextItemRenderer(EntityRendererProvider.Context context) {
        return ClientItemRenderer.INSTANCE;
    }

    /** BlockEntityRendererProvider.Context.getItemRenderer() */
    public static ClientItemRenderer blockItemRenderer(BlockEntityRendererProvider.Context context) {
        return ClientItemRenderer.INSTANCE;
    }

    /** Minecraft.getBlockRenderer() */
    public static ClientBlockRenderDispatcher blockRenderer(Minecraft minecraft) {
        return ClientBlockRenderDispatcher.INSTANCE;
    }

    public static ClientBlockRenderDispatcher entityBlockRenderer(EntityRendererProvider.Context context) {
        return ClientBlockRenderDispatcher.INSTANCE;
    }

    public static ClientBlockRenderDispatcher blockEntityBlockRenderer(BlockEntityRendererProvider.Context context) {
        return ClientBlockRenderDispatcher.INSTANCE;
    }

    public static FirstPersonHandsAndItemsRenderer contextItemInHandRenderer(EntityRendererProvider.Context context) {
        return Client30Skulls.itemInHandRenderer(context.getEntityRenderDispatcher());
    }

    /** ModelManager.getBlockModelShaper() */
    public static ClientBlockModelShaper blockModelShaper(ModelManager models) {
        return ClientBlockRenderDispatcher.INSTANCE.getBlockModelShaper();
    }
}
