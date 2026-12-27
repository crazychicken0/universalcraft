package dev.universalcraft.shim;

import dev.universalcraft.screens33.mixin.S33ContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;


/** Calls of old screens and tooltips (screens33-26.rules). */
public final class S33Calls {
    private S33Calls() {
    }

    /** AbstractContainerScreen.hoveredSlot, which is a widget's slot now. */
    public static Slot hoveredSlot(AbstractContainerScreen<?> screen) {
        SlotWidget widget = ((S33ContainerScreenAccessor) screen).universalcraft$hoveredSlot();
        return widget == null ? null : widget.slot();
    }
}
