package dev.universalcraft.shim;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.Component;

/**
 * AbstractButton as it was until 1.21.11, when its renderWidget drew the button sprite and the label by default. On
 * 26.4 that drawing is extractContents, which is abstract; this gives it the body the game's own Button.Plain has.
 * gui3-26.rules makes old mods' AbstractButton subclasses extend this.
 */
public abstract class GuiOldAbstractButton extends AbstractButton {
    protected GuiOldAbstractButton(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}
