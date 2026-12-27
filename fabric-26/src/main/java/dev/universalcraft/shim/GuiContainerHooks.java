package dev.universalcraft.shim;

import net.minecraft.world.inventory.Slot;

/** What GuiContainerMixin adds to every AbstractContainerScreen, for GuiScreens to reach from static shims. */
public interface GuiContainerHooks {
    /** 1.21's private isHovering(slot, mouseX, mouseY): the slot's 16x16 square. */
    boolean universalcraft$isHovering(Slot slot, double mouseX, double mouseY);

    int universalcraft$leftPos();

    int universalcraft$topPos();
}
