package dev.universalcraft.gui4.mixin;

import dev.universalcraft.shim.GuiSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Before a slot widget draws its slot, the container screen's renderSlot of before 26.1 is asked (GuiSlots), as the
 * game asked it for every active slot. A slot it moved moves the widget by as much; one it did not draw is not drawn.
 */
@Mixin(SlotWidget.class)
abstract class GuiSlotWidgetMixin {
    @Shadow @Final private Slot slot;
    @Shadow @Final protected Minecraft minecraft;

    /** Where the slot and the widget were last seen. A screen that moves a slot (a new layout) takes its widget along. */
    @Unique private int universalcraft$slotX, universalcraft$slotY, universalcraft$x, universalcraft$y;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$placed(CallbackInfo info) {
        universalcraft$remember();
    }

    @Unique
    private void universalcraft$remember() {
        AbstractWidget widget = (AbstractWidget) (Object) this;
        universalcraft$slotX = slot.x;
        universalcraft$slotY = slot.y;
        universalcraft$x = widget.getX();
        universalcraft$y = widget.getY();
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void universalcraft$askScreen(GuiGraphicsExtractor g, CallbackInfo info) {
        AbstractWidget widget = (AbstractWidget) (Object) this;
        // a widget the game has placed again since is where the slot is now; one it left alone follows the slot
        if (slot.x != universalcraft$slotX && widget.getX() == universalcraft$x) widget.setX(widget.getX() + slot.x - universalcraft$slotX);
        if (slot.y != universalcraft$slotY && widget.getY() == universalcraft$y) widget.setY(widget.getY() + slot.y - universalcraft$slotY);
        universalcraft$remember();
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen) || !slot.isActive()) return;
        int x = slot.x, y = slot.y;
        boolean draw = GuiSlots.ask(screen, g, slot);
        if (slot.x != x) widget.setX(widget.getX() + slot.x - x);
        if (slot.y != y) widget.setY(widget.getY() + slot.y - y);
        universalcraft$remember();
        if (!draw) info.cancel();
    }
}
