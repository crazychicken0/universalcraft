package dev.universalcraft.client.mixin;

import dev.universalcraft.shim.ClientColors;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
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

/**
 * The copy for 26.4 (see the 1.21.10 copy). Layers drawn from old models of Forge's loaders, whose quads go to Fabric's
 * emitter rather than the layer, are tinted by ModelsItemModel26 itself.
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
            IntList tints = layer.tintLayers();
            ItemQuads quads = ((LayerRenderStateAccess) layer).universalcraft$quads();
            if (!tints.isEmpty() || quads == null) continue;
            int max = -1;
            for (BakedQuad q : quads.all()) max = Math.max(max, q.materialInfo().tintIndex());
            for (int t = 0; t <= max; t++) tints.add(ClientColors.itemColor(stack, t));
        }
    }
}
