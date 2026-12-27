package dev.universalcraft.client.mixin;

import dev.universalcraft.shim.ClientColors;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Item colours of the old kind (ClientColors) on the item's own layers: an item whose model definition names no tints
 * gets, for every tint index its quads use, the colour its old ItemColor gives, as the old item renderer coloured each
 * tinted quad. Tints the item's definition names are left alone. The 26.4 copy does the same with 26.4's layers.
 */
@Mixin(ItemModelResolver.class)
abstract class ClientTintsMixin {
    @Unique
    private static final ThreadLocal<ArrayDeque<Integer>> universalcraft$starts = ThreadLocal.withInitial(ArrayDeque::new);

    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void universalcraft$start(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed,
                                      CallbackInfo info) {
        universalcraft$starts.get().push(((ItemStackRenderStateAccess) state).universalcraft$activeLayerCount());
    }

    @Inject(method = "appendItemLayers", at = @At("RETURN"))
    private void universalcraft$tint(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed,
                                     CallbackInfo info) {
        Integer start = universalcraft$starts.get().poll();
        if (start == null || !ClientColors.hasItemColor(stack.getItem())) return;
        ItemStackRenderStateAccess s = (ItemStackRenderStateAccess) state;
        for (int i = start; i < s.universalcraft$activeLayerCount(); i++) {
            ItemStackRenderState.LayerRenderState layer = s.universalcraft$layers()[i];
            LayerRenderStateAccess a = (LayerRenderStateAccess) layer;
            if (a.universalcraft$tintLayers().length > 0) continue;
            int max = -1;
            List<BakedQuad> quads = a.universalcraft$quads();
            for (BakedQuad q : quads) max = Math.max(max, q.tintIndex());
            if (max < 0) continue;
            int[] tints = layer.prepareTintLayers(max + 1);
            for (int t = 0; t <= max; t++) tints[t] = ClientColors.itemColor(stack, t);
        }
    }
}
