package dev.universalcraft.shim;

import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** Smaller client calls of 1.20 GUI code that are gone (rules in gui2.rules); the 26.4 copy, whose atlas manager moved. */
public final class GuiLegacy {
    private GuiLegacy() {}

    /**
     * Minecraft.getTextureAtlas(atlas): the sprites of an atlas by name (blocks: textures/atlas/blocks.png), now kept by
     * the atlas manager. A name that is not an atlas is refused, as the old call failed for it.
     */
    public static Function<Identifier, TextureAtlasSprite> textureAtlas(Minecraft mc, Identifier atlas) {
        Identifier id = atlasId(atlas);
        TextureAtlas a = mc.getAtlasManager().getAtlasOrThrow(id);
        if (!id.equals(AtlasIds.BLOCKS)) return a::getSprite;
        // 1.20's blocks atlas held the item textures too, which now have an atlas of their own.
        TextureAtlas items = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
        return sprite -> {
            TextureAtlasSprite found = a.getSprite(sprite);
            if (found != a.missingSprite()) return found;
            TextureAtlasSprite item = items.getSprite(sprite);
            return item != items.missingSprite() ? item : found;
        };
    }

    /** The atlas's id for the name 1.20 code gave it, its texture's: textures/atlas/blocks.png is now the atlas "blocks". */
    public static Identifier atlasId(Identifier atlas) {
        String path = atlas.getPath();
        if (!path.startsWith("textures/atlas/") || !path.endsWith(".png")) return atlas;
        return Identifier.fromNamespaceAndPath(atlas.getNamespace(), path.substring("textures/atlas/".length(), path.length() - 4));
    }

    /**
     * RenderSystem.colorMask(red, green, blue, alpha). GUI code turned off alpha writes around a draw (the old slot
     * highlight did) so the frame's alpha stayed as it was; GUI draws now go to the game's opaque main target, whose
     * alpha nothing reads, so with all three colours on there is nothing to do. Masking a colour has no equivalent for
     * a GuiGraphics draw and is refused rather than drawn wrong.
     */
    public static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        if (!(red && green && blue)) {
            throw new UnsupportedOperationException("UniversalCraft: RenderSystem.colorMask with a colour turned off has no GUI equivalent");
        }
    }

    /** ComponentContents.EMPTY of 1.20.1: the contents of an empty text, a plain text with nothing in it since 1.20.3. */
    public static net.minecraft.network.chat.ComponentContents emptyContents() {
        return net.minecraft.network.chat.contents.PlainTextContents.EMPTY;
    }
}