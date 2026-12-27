package dev.universalcraft.gui4.mixin;

import dev.universalcraft.shim.GuiSlots;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The renderSlot(graphics, slot) of container screens before 26.1, under the name gui4-26.rules gives it (see
 * GuiSlots). Old screens override it; their super calls reach this base.
 */
@Mixin(AbstractContainerScreen.class)
abstract class GuiSlotScreenMixin implements GuiSlots.Hooks {
    protected void universalcraft$renderSlot(GuiGraphicsExtractor g, Slot slot) {
        GuiSlots.drawn();
    }

    @Override
    public void universalcraft$askSlot(GuiGraphicsExtractor g, Slot slot) {
        universalcraft$renderSlot(g, slot);
    }
}
