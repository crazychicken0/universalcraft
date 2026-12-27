package dev.universalcraft.shim;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Button as it was until 1.21.11: a class one could extend without drawing anything, the game drawing the button's
 * sprite and label. On 26.4 Button is abstract and that drawing is Button.Plain's, which this extends (gui3-26.rules
 * makes old mods' Button subclasses extend this). A mod that drew its own button overrides extractContents instead
 * (gui26.rules adapts renderWidget to it).
 */
public class GuiOldButton extends Button.Plain {
    protected GuiOldButton(int x, int y, int width, int height, Component message, Button.OnPress onPress, Button.CreateNarration narration) {
        super(x, y, width, height, message, onPress, narration);
    }
}
