package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

/** The copy for 26.4, with Mojang's names (rule in client27-26.rules). See the 1.21.10 copy. */
public class ClientEffectTextures {
    static final ClientEffectTextures INSTANCE = new ClientEffectTextures();

    protected ClientEffectTextures() {
    }

    /** Minecraft.getMobEffectTextures() */
    public static ClientEffectTextures of(Minecraft minecraft) {
        return INSTANCE;
    }

    public TextureAtlasSprite getSprite(Identifier id) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id.withPrefix("mob_effect/"));
    }

    public TextureAtlasSprite get(MobEffect effect) {
        Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return getSprite(id == null ? Identifier.withDefaultNamespace("missingno") : id);
    }
}
