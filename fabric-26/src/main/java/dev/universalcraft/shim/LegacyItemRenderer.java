package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * NeoForge 1.21.1's BlockEntityWithoutLevelRenderer: the code that draws an item whose model is "builtin/entity". Mods
 * extend it; {@link dev.universalcraft.models.NeoItemModel26} calls it. The one the game had for its own items is gone,
 * so this one draws nothing.
 */
public class LegacyItemRenderer {
    public LegacyItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, RenderBuffers buffers, int light, int overlay) {
    }

    public void onResourceManagerReload(ResourceManager resources) {
    }
}
