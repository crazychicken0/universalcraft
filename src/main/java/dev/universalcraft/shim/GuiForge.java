package dev.universalcraft.shim;

import dev.universalcraft.gui.ForgeOverlays;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's ForgeGui, which gui.rules turns into the game's Gui (Minecraft.gui is a plain Gui here, so mods' checks that
 * it is a ForgeGui hold), and the 1.20.1 Gui members mods call that are gone.
 */
public final class GuiForge {
    private GuiForge() {}

    public static int leftHeight(Gui gui) { return ForgeOverlays.leftHeight; }

    public static void setLeftHeight(Gui gui, int value) { ForgeOverlays.leftHeight = value; }

    public static int rightHeight(Gui gui) { return ForgeOverlays.rightHeight; }

    public static void setRightHeight(Gui gui, int value) { ForgeOverlays.rightHeight = value; }

    public static boolean shouldDrawSurvivalElements(Gui gui) { return ForgeOverlays.survival(); }

    /**
     * ForgeGui.setupOverlayRenderState(blend, depthTest) set RenderSystem's blending and depth test and the
     * position-texture shader for the draws after it. GuiGraphics draws now each carry their own pipeline (blended,
     * no depth test, the GUI shaders), so there is no state left for it to set.
     */
    public static void setupOverlayRenderState(Gui gui, boolean blend, boolean depthTest) {
    }

    /**
     * Gui.renderSlot(graphics, x, y, partialTick, player, stack, seed) of 1.20.1, a hotbar slot: the item squeezed
     * while its pick-up animation runs, then its count and bar.
     */
    public static void renderSlot(Gui gui, GuiGraphics g, int x, int y, float partialTick, Player player, ItemStack stack, int seed) {
        if (stack.isEmpty()) return;
        float pop = stack.getPopTime() - partialTick;
        if (pop > 0.0F) {
            float s = 1.0F + pop / 5.0F;
            g.pose().pushMatrix();
            g.pose().translate(x + 8, y + 12);
            g.pose().scale(1.0F / s, (s + 1.0F) / 2.0F);
            g.pose().translate(-(x + 8), -(y + 12));
        }
        GuiDraw.itemFor(g, player, player.level(), stack, x, y, seed);
        if (pop > 0.0F) g.pose().popMatrix();
        dev.universalcraft.gui.ForgeKeys.itemDecorations(g, stack, x, y);
    }
}
