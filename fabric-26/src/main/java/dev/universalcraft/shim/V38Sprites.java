package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatterns;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;

/** What an old mod's own sprite source needs that 26.4 changed (rules in play38-26.rules). */
public final class V38Sprites {
    private V38Sprites() {
    }

    /**
     * Sheets.SHIELD_MATERIALS of 1.20.1: a sprite for each banner pattern on a shield. Patterns are data now and not
     * yet known while atlases load, so this lists the game's own patterns; patterns of mods and data packs are not in it.
     */
    public static Map<ResourceKey<BannerPattern>, SpriteId> shieldMaterials() {
        Identifier atlas = Identifier.withDefaultNamespace("textures/atlas/shield_patterns.png");
        Map<ResourceKey<BannerPattern>, SpriteId> materials = new LinkedHashMap<>();
        for (Field field : BannerPatterns.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != ResourceKey.class) continue;
            try {
                @SuppressWarnings("unchecked")
                ResourceKey<BannerPattern> key = (ResourceKey<BannerPattern>) field.get(null);
                materials.put(key, new SpriteId(atlas, key.identifier().withPrefix("entity/shield/")));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return materials;
    }

    /** AnimationMetadataSection.EMPTY: no animation, which {@link #contents} takes. */
    public static AnimationMetadataSection noAnimation() {
        return null;
    }

    /** new SpriteContents(name, size, image, animation, forgeMetadata): the old sources give no animation. */
    public static SpriteContents contents(Identifier name, FrameSize size, NativeImage image, AnimationMetadataSection animation,
                                          Object forgeMetadata) {
        return new SpriteContents(name, size, image);
    }

    /** For a super call of the old SpriteSupplier.get(), which had no loader. */
    public static SpriteResourceLoader noLoader() {
        return null;
    }
}
