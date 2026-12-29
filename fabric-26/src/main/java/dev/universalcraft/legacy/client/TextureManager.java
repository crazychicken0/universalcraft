package dev.universalcraft.legacy.client;

import net.minecraft.resources.Identifier;

/** 1.12.2 bound a texture and then drew from it. */
public class TextureManager {
    static final TextureManager INSTANCE = new TextureManager();

    public void func_110577_a(Identifier texture) {
        Draw.texture = texture;
    }
}
