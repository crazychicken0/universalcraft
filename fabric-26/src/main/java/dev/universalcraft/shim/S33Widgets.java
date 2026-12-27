package dev.universalcraft.shim;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** ImageButton of before 1.20.2: a region of a texture, with the hovered picture some pixels below it. */
public final class S33Widgets {
    private S33Widgets() {
    }

    public static ImageButton imageButton(int x, int y, int width, int height, int u, int v, int hoverOffset,
            Identifier texture, Button.OnPress onPress) {
        return new Old(x, y, width, height, u, v, hoverOffset, texture, 256, 256, onPress, Component.empty());
    }

    public static ImageButton imageButtonSized(int x, int y, int width, int height, int u, int v, int hoverOffset,
            Identifier texture, int textureWidth, int textureHeight, Button.OnPress onPress) {
        return new Old(x, y, width, height, u, v, hoverOffset, texture, textureWidth, textureHeight, onPress, Component.empty());
    }

    public static ImageButton imageButtonNamed(int x, int y, int width, int height, int u, int v, int hoverOffset,
            Identifier texture, int textureWidth, int textureHeight, Button.OnPress onPress, Component message) {
        return new Old(x, y, width, height, u, v, hoverOffset, texture, textureWidth, textureHeight, onPress, message);
    }

    private static final class Old extends ImageButton {
        private final Identifier texture;
        private final int u;
        private final int v;
        private final int hoverOffset;
        private final int textureWidth;
        private final int textureHeight;

        private Old(int x, int y, int width, int height, int u, int v, int hoverOffset, Identifier texture,
                int textureWidth, int textureHeight, Button.OnPress onPress, Component message) {
            super(x, y, width, height, new WidgetSprites(texture), onPress, message);
            this.texture = texture;
            this.u = u;
            this.v = v;
            this.hoverOffset = hoverOffset;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            // The recipe book button's texture of before 1.20.2 is a pair of sprites now; its old file is gone.
            if (texture.equals(Identifier.withDefaultNamespace("textures/gui/recipe_button.png"))) {
                graphics.blitSprite(GuiBlend.textured(), Identifier.withDefaultNamespace((isHovered() || isFocused())
                        ? "recipe_book/button_highlighted" : "recipe_book/button"), getX(), getY(), getWidth(), getHeight());
                return;
            }
            graphics.blit(GuiBlend.textured(), texture, getX(), getY(), u,
                    v + ((isHovered() || isFocused()) ? hoverOffset : 0), getWidth(), getHeight(), textureWidth, textureHeight);
        }
    }
}