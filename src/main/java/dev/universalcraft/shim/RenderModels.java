package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;

import java.util.function.Function;

/** Sprites, materials, quads and models as mods made before 1.21.5 to 1.21.9 used them (rules in render.rules). */
public final class RenderModels {
    private RenderModels() {}

    /** TextureAtlasSprite.getU(double): took the position in sixteenths of the sprite; now a fraction. */
    public static float spriteU(TextureAtlasSprite s, double u) {
        return s.getU((float) (u / 16.0));
    }

    /** TextureAtlasSprite.getV(double), the same. */
    public static float spriteV(TextureAtlasSprite s, double v) {
        return s.getV((float) (v / 16.0));
    }

    /** Material.sprite(): since 1.21.9 the atlases are the atlas manager's, which looks the material up. */
    public static TextureAtlasSprite materialSprite(Material m) {
        return Minecraft.getInstance().getAtlasManager().get(m);
    }

    /** Material.buffer(buffers, renderType): now told where to look sprites up, the same atlas manager. */
    public static VertexConsumer materialBuffer(Material m, MultiBufferSource buffers, Function<ResourceLocation, RenderType> type) {
        return m.buffer(Minecraft.getInstance().getAtlasManager(), buffers, type);
    }

    /** ModelManager.getAtlas(location): the atlases moved to the atlas manager in 1.21.9. */
    public static TextureAtlas atlas(ModelManager models, ResourceLocation location) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(location);
    }

    /** Model.renderToBuffer(pose, buffer, light, overlay, r, g, b, a): the colour is one packed int since 1.21. */
    public static void renderModel(Model<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        model.renderToBuffer(pose, buffer, light, overlay, ARGB.colorFromFloat(a, r, g, b));
    }

    /**
     * ItemRenderer.getArmorFoilBuffer(buffers, type, noEntity, foil): the armour glint over the armour's own buffer.
     * 1.20.1 had a second glint for armour drawn without an entity; since 1.21 the game uses the entity one for both.
     */
    public static VertexConsumer armorFoilBuffer(MultiBufferSource buffers, RenderType type, boolean noEntity, boolean foil) {
        return foil ? VertexMultiConsumer.create(buffers.getBuffer(RenderType.armorEntityGlint()), buffers.getBuffer(type)) : buffers.getBuffer(type);
    }

    // BakedQuad became a record in 1.21.5.
    public static int[] quadVertices(BakedQuad q) { return q.vertices(); }
    public static int quadTintIndex(BakedQuad q) { return q.tintIndex(); }
    public static Direction quadDirection(BakedQuad q) { return q.direction(); }
    public static TextureAtlasSprite quadSprite(BakedQuad q) { return q.sprite(); }
    public static boolean quadShade(BakedQuad q) { return q.shade(); }

    /** new BakedQuad(vertices, tint, direction, sprite, shade): the light it emits, added in 1.21.5, was none. */
    public static BakedQuad newQuad(int[] vertices, int tintIndex, Direction direction, TextureAtlasSprite sprite, boolean shade) {
        return new BakedQuad(vertices, tintIndex, direction, sprite, shade, 0);
    }
}
