package net.minecraftforge.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;

/** An overlay and its id, as Forge's RenderGuiOverlayEvent names the overlay being drawn. */
public record NamedGuiOverlay(ResourceLocation id, IGuiOverlay overlay) {
}
