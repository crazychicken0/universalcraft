package dev.universalcraft.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The layers an item stack resolved to, for old code that looked at an item's model (ClientModels26). */
@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccess {
    @Accessor("activeLayerCount")
    int universalcraft$activeLayerCount();

    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] universalcraft$layers();
}
