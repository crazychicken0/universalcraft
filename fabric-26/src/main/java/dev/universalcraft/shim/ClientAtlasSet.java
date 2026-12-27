package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AtlasSet of before 1.21.9, the model manager's texture atlases (rules in client26-26.rules). 26.4 keeps them in the
 * AtlasManager. {@link #atlases} holds each atlas under its name, as it is at the time it is asked for. The old map
 * held AtlasSet.AtlasEntry values, a class 26.4 lacks; code that reads them stays reported for that class.
 */
public class ClientAtlasSet {
    public final Map<Identifier, TextureAtlas> atlases;

    ClientAtlasSet(Map<Identifier, TextureAtlas> atlases) {
        this.atlases = atlases;
    }

    /** ModelManager.atlases */
    public static ClientAtlasSet of(ModelManager models) {
        Map<Identifier, TextureAtlas> map = new LinkedHashMap<>();
        Minecraft.getInstance().getAtlasManager().forEach(map::put);
        return new ClientAtlasSet(Collections.unmodifiableMap(map));
    }

    /** getAtlas(location) */
    public TextureAtlas getAtlas(Identifier location) {
        return atlases.get(location);
    }
}
