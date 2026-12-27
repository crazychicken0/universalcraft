package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AtlasSet of before 1.21.9 (class_4724), the model manager's texture atlases (rules in client29.rules). Since 1.21.9
 * the game keeps them in the AtlasManager. The field holds each atlas under its name, as it is when asked for; it has
 * the old field's intermediary name (AtlasSet.atlases). The old map held AtlasSet.AtlasEntry values, a class the game
 * no longer has; code that reads them stays reported for that class. The fabric-26 copy is the one for 26.4.
 */
public class ClientAtlasSet {
    public final Map<ResourceLocation, TextureAtlas> field_21746;

    ClientAtlasSet(Map<ResourceLocation, TextureAtlas> atlases) {
        this.field_21746 = atlases;
    }

    /** ModelManager.atlases */
    public static ClientAtlasSet of(ModelManager models) {
        Map<ResourceLocation, TextureAtlas> map = new LinkedHashMap<>();
        Minecraft.getInstance().getAtlasManager().forEach(map::put);
        return new ClientAtlasSet(Collections.unmodifiableMap(map));
    }
}
