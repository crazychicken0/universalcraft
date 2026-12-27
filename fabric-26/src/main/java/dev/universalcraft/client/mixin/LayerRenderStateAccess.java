package dev.universalcraft.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** One layer of a resolved item: its quads and transforms (ClientModels26, ClientItemTints). */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface LayerRenderStateAccess {
    @Accessor("quads")
    ItemQuads universalcraft$quads();

    @Accessor("itemTransform")
    ItemTransform universalcraft$itemTransform();

    @Accessor("localTransform")
    Matrix4f universalcraft$localTransform();
}
