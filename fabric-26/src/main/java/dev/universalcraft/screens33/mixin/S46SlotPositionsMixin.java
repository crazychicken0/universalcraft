package dev.universalcraft.screens33.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Screens from before 26.x move by setting leftPos (beside an open recipe book, say), which was all it took: slots were
 * drawn relative to it. Their widgets now have places of their own, so those are moved after it here.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class S46SlotPositionsMixin {
    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Unique
    private int universalcraft$slotsAtX = Integer.MIN_VALUE;

    @Unique
    private int universalcraft$slotsAtY = Integer.MIN_VALUE;

    @Shadow
    public abstract void updateScreenPositions();

    @Inject(method = "extractContents", at = @At("HEAD"))
    private void universalcraft$moveSlots(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (leftPos == universalcraft$slotsAtX && topPos == universalcraft$slotsAtY) return;
        universalcraft$slotsAtX = leftPos;
        universalcraft$slotsAtY = topPos;
        updateScreenPositions();
    }
}
