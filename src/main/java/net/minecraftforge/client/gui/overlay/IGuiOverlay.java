package net.minecraftforge.client.gui.overlay;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Forge's HUD overlay. Forge passed its ForgeGui; gui.rules turns ForgeGui into the game's Gui (which is what
 * {@code Minecraft.gui} is here), with ForgeGui's own members kept by GuiForge, so the first parameter is a Gui.
 */
@FunctionalInterface
public interface IGuiOverlay {
    void render(Gui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight);
}
