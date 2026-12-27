package dev.universalcraft.shim;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

/**
 * AbstractContainerScreen.renderSlot(graphics, slot) of before 26.1, which old screens overrode to decide whether and
 * where a slot is drawn, calling super to draw it. 26.4 draws slots as SlotWidgets. gui4-26.rules renames the method
 * universalcraft$renderSlot, which GuiSlotScreenMixin gives every container screen; GuiSlotWidgetMixin asks it before a
 * slot widget draws its slot: the base only notes that the slot is drawn, so a screen's override that returns without
 * calling super hides the slot, and one that moves the slot first moves the widget with it.
 */
public final class GuiSlots {
    private GuiSlots() {}

    private static boolean drawn;

    /** What GuiSlotScreenMixin adds to every AbstractContainerScreen. */
    public interface Hooks {
        void universalcraft$askSlot(GuiGraphicsExtractor g, Slot slot);
    }

    /** The base renderSlot: before 26.1 it drew the slot, which the slot widget now does. */
    public static void drawn() { drawn = true; }

    /**
     * Calls the screen's renderSlot(graphics, slot) as the game of before 26.1 did, the pose moved to the screen's
     * corner, and tells whether it went on to the base, which drew the slot.
     */
    public static boolean ask(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g, Slot slot) {
        GuiContainerHooks corner = (GuiContainerHooks) screen;
        boolean outer = drawn;
        drawn = false;
        g.pose().pushMatrix();
        g.pose().translate(corner.universalcraft$leftPos(), corner.universalcraft$topPos());
        try {
            ((Hooks) screen).universalcraft$askSlot(g, slot);
            return drawn;
        } finally {
            g.pose().popMatrix();
            drawn = outer;
        }
    }
}
