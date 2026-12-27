package dev.universalcraft.shim;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * tinkers40: old armour models asked for one buffer that draws their texture and, over it, the glint. 26.4 does both in
 * one render type made from the texture, so the types the old-named shims hand out remember theirs.
 */
public final class T40Glint {
    private static final Map<RenderType, Identifier> TEXTURES = new WeakHashMap<>();

    private T40Glint() { }

    static RenderType remember(RenderType type, Identifier texture) {
        synchronized (TEXTURES) {
            TEXTURES.put(type, texture);
        }
        return type;
    }

    /** The type that draws {@code type}'s texture with the glint, or null if its texture is not known. */
    static RenderType glint(RenderType type) {
        synchronized (TEXTURES) {
            Identifier texture = TEXTURES.get(type);
            return texture == null ? null : RenderTypes.armorCutoutNoCullGlint(texture);
        }
    }
}
