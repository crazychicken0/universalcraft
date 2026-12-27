package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import org.slf4j.LoggerFactory;

/**
 * RecipeBookComponent of before 1.21.2, for the screen of a mod's machine (class rule in screens33-26.rules). 26.4's book
 * works on recipe displays and cannot be extended by the old subclasses. This one is always closed: the screen opens,
 * draws and takes the mouse as with the book shut. That the book is missing is logged once.
 */
public class S33RecipeBook implements Renderable, GuiEventListener, NarratableEntry {
    private static boolean said;

    protected Minecraft minecraft;
    protected RecipeBookMenu menu;
    protected int width;
    protected int height;

    public S33RecipeBook() {
        if (!said) {
            said = true;
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: the recipe book of {} is not translated to this "
                    + "version; it stays closed", getClass().getName());
        }
    }

    public void init(int width, int height, Minecraft minecraft, boolean tooNarrow, RecipeBookMenu menu) {
        this.width = width;
        this.height = height;
        this.minecraft = minecraft;
        this.menu = menu;
    }

    public int updateScreenPosition(int width, int imageWidth) {
        return (width - imageWidth) / 2;
    }

    public void toggleVisibility() {
    }

    public boolean isVisible() {
        return false;
    }

    protected void setVisible(boolean visible) {
    }

    public void tick() {
    }

    public void recipesUpdated() {
    }

    public void slotClicked(Slot slot) {
    }

    public void renderGhostRecipe(GuiGraphicsExtractor graphics, int left, int top, boolean large, float partialTick) {
    }

    public void renderTooltip(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return false;
    }

    /** As the closed book answered: a click outside the screen is outside. */
    public boolean hasClickedOutside(double x, double y, int left, int top, int imageWidth, int imageHeight, int button) {
        return true;
    }

    @Override
    public void setFocused(boolean focused) {
    }

    @Override
    public boolean isFocused() {
        return false;
    }

    @Override
    public NarrationPriority narrationPriority(net.minecraft.client.gui.narration.NarrationTrigger trigger) {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }
}