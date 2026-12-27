package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * The copy for 26.4, where MultiBufferSource is RenderBuffers. Forge's RenderItemInFrameEvent on MinecraftForge.EVENT_BUS (area client30): an item frame is about to draw the map or
 * item it holds; cancelling it skips that drawing. Posted by Client30ItemFrameMixin where Forge posted it, after the
 * game turned the pose by the frame's rotation and before it draws the map or item, for every frame the game made
 * from an entity; and by old renderers that post it themselves. The buffers record what a listener writes and hand it
 * to the frame being drawn (RenderCapture). The light is the frame's packed light, as Forge passed it.
 */
@Cancelable
public class RenderItemInFrameEvent extends Event {
    private final ItemStack itemStack;
    private final ItemFrame itemFrameEntity;
    private final ItemFrameRenderer<?> renderer;
    private final PoseStack poseStack;
    private final dev.universalcraft.shim.RenderBuffers multiBufferSource;
    private final int packedLight;

    public RenderItemInFrameEvent(ItemFrame itemFrame, ItemFrameRenderer<?> renderer, PoseStack poseStack, dev.universalcraft.shim.RenderBuffers multiBufferSource, int packedLight) {
        this.itemStack = itemFrame.getItem();
        this.itemFrameEntity = itemFrame;
        this.renderer = renderer;
        this.poseStack = poseStack;
        this.multiBufferSource = multiBufferSource;
        this.packedLight = packedLight;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public ItemFrame getItemFrameEntity() {
        return itemFrameEntity;
    }

    public ItemFrameRenderer<?> getRenderer() {
        return renderer;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public dev.universalcraft.shim.RenderBuffers getMultiBufferSource() {
        return multiBufferSource;
    }

    public int getPackedLight() {
        return packedLight;
    }
}
