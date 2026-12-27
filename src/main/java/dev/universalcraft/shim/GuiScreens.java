package dev.universalcraft.shim;

import dev.universalcraft.gui.mixin.GuiEntryAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

/** Screens, lists and render state as old GUI code used them (rules in gui.rules). */
public final class GuiScreens {
    private GuiScreens() {}

    /**
     * Screen.renderBackground(graphics), 1.20.1, called by a screen from its own render(). Since 1.20.2 the game draws
     * the background itself before render() (Screen.renderWithTooltipAndSubtitles), and drawing it again blurs twice,
     * which the game refuses; so the call has nothing left to do. A mod's override of it is still called, by the game.
     */
    public static void backgroundAlreadyDrawn(Screen screen, GuiGraphics g) {}

    /** The partial tick the new renderBackground gets, where old callers gave none. */
    public static float partialTick(GuiGraphics g) {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    // AbstractSelectionList.Entry.render(graphics, index, top, left, width, height, mouseX, mouseY, hovered, partialTick),
    // until 1.21.8, and renderContent(graphics, mouseX, mouseY, hovered, partialTick) since: what the list passed then.
    // the entry is passed as Object because AbstractSelectionList.Entry is a protected class
    public static int entryIndex(Object e) {
        AbstractSelectionList<?> list = ((GuiEntryAccess) e).universalcraft$list();
        return list == null ? -1 : list.children().indexOf(e);
    }
    public static int entryTop(Object e) { return ((GuiEntryAccess) e).universalcraft$contentY(); }
    public static int entryLeft(Object e) { return ((GuiEntryAccess) e).universalcraft$contentX(); }
    public static int entryWidth(Object e) { return ((GuiEntryAccess) e).universalcraft$contentWidth(); }
    public static int entryHeight(Object e) { return ((GuiEntryAccess) e).universalcraft$contentHeight(); }

    // ---- RenderSystem state that GUI code set before drawing with GuiGraphics ----
    /** The texture old code bound before drawing; GuiGraphics now takes it as an argument, so it is only remembered. */
    private static ResourceLocation shaderTexture;
    public static void shaderTexture(int unit, ResourceLocation texture) { if (unit == 0) shaderTexture = texture; }
    public static ResourceLocation lastShaderTexture() { return shaderTexture; }

    /**
     * enableBlend / disableBlend / defaultBlendFunc. Since 1.21.5 blending belongs to the pipeline of each draw, and
     * all GUI pipelines blend translucently, which is what defaultBlendFunc set; there is no global switch left to set.
     */
    public static void blendState() {}
    /** enableDepthTest / disableDepthTest: GUI drawing since 1.21.6 has no depth; order decides. */
    public static void depthState() {}

    /** Forge's AbstractContainerScreen.getMinecraft(): the screen's own minecraft field, which is the game. */
    public static net.minecraft.client.Minecraft minecraft(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
        return net.minecraft.client.Minecraft.getInstance();
    }

    /** EditBox.tick() blinked the cursor until 1.20.2; the cursor blinks by the clock since, so there is nothing to tick. */
    public static void editBoxTick(net.minecraft.client.gui.components.EditBox box) {}

    /** Slot.getSlotIndex() was Forge's name for the slot's index in its container. */
    public static int slotIndex(net.minecraft.world.inventory.Slot slot) { return slot.getContainerSlot(); }
}