package dev.universalcraft.client.mixin;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** One layer of a resolved item: its quads and tint layers (ClientTintsMixin). 26.4 has its own copy. */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface LayerRenderStateAccess {
    @Accessor("quads")
    List<BakedQuad> universalcraft$quads();

    @Accessor("tintLayers")
    int[] universalcraft$tintLayers();
}
