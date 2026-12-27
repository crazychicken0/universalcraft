package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

/**
 * MobEffectTextureManager, gone since 1.21.2 (rule "class" in client27.rules). It held the mob_effects atlas, stitched
 * from textures/mob_effect; the game now stitches that folder into the GUI atlas under the prefix "mob_effect/"
 * (atlases/gui.json), so the sprite an old id named is the GUI atlas's sprite of the prefixed id. Methods carry the
 * intermediary names old mods call them by on 1.21.10 (getSprite, get); the 26.4 copy has Mojang's.
 */
public class ClientEffectTextures {
    static final ClientEffectTextures INSTANCE = new ClientEffectTextures();

    protected ClientEffectTextures() {
    }

    /** Minecraft.getMobEffectTextures() */
    public static ClientEffectTextures of(Minecraft minecraft) {
        return INSTANCE;
    }

    /** getSprite(id): the sprite of textures/mob_effect/[id path].png of the id's namespace. */
    public TextureAtlasSprite method_18667(ResourceLocation id) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id.withPrefix("mob_effect/"));
    }

    /** get(effect): the sprite named by the effect's registry id. */
    public TextureAtlasSprite method_18663(MobEffect effect) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return method_18667(id == null ? ResourceLocation.withDefaultNamespace("missingno") : id);
    }
}
