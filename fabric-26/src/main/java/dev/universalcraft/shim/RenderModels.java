package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Function;

/**
 * The copy for 26.4 (rules in render.rules). 26.1 renamed the old Material, an atlas and a texture, to SpriteId, and
 * MultiBufferSource is {@link RenderBuffers}. BakedQuad no longer keeps its vertices as an int array: it keeps four
 * positions, four packed texture coordinates and its material. The quad methods below give old code the array it read,
 * laid out as before (eight ints a vertex: x, y, z, colour, u, v, light, normal), and build quads from one.
 *
 * <p>ItemRenderer.getArmorFoilBuffer has no copy: 26.4 draws glint with render types of its own per texture, not as a
 * second buffer over any render type, so mods that call it stay blocked on 26.4.
 */
public final class RenderModels {
    private RenderModels() {}

    private static final int INTS = 8;

    public static float spriteU(TextureAtlasSprite s, double u) {
        return s.getU((float) (u / 16.0));
    }

    public static float spriteV(TextureAtlasSprite s, double v) {
        return s.getV((float) (v / 16.0));
    }

    /** Material.sprite(): the atlas manager looks the sprite up, as in 1.21.9 to 1.21.11. */
    public static TextureAtlasSprite materialSprite(SpriteId m) {
        return Minecraft.getInstance().getAtlasManager().get(m);
    }

    /** Material.buffer(buffers, renderType): the material's render type's buffer, mapped to the sprite, as 1.21.11 did. */
    public static VertexConsumer materialBuffer(SpriteId m, RenderBuffers buffers, Function<Identifier, RenderType> type) {
        if (V38Signs.SIGN_SHEET.equals(m.atlasLocation())) {
            Identifier texture = m.texture().withPrefix("textures/").withSuffix(".png");
            return buffers.getBuffer(type.apply(texture));
        }
        return materialSprite(m).wrap(buffers.getBuffer(m.renderType(type)));
    }

    public static TextureAtlas atlas(ModelManager models, Identifier location) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(GuiLegacy.atlasId(location));
    }

    public static void renderModel(Model<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        model.renderToBuffer(pose, buffer, light, overlay, ARGB.colorFromFloat(a, r, g, b));
    }

    public static int quadTintIndex(BakedQuad q) {
        return q.materialInfo().tintIndex();
    }

    /** BakedQuad.isTinted(): whether it has a tint index. */
    public static boolean quadTinted(BakedQuad q) {
        return q.materialInfo().isTinted();
    }

    /** BakedQuad.lightEmission(), 1.21.5 to 1.21.11: now part of its material. */
    public static int quadLightEmission(BakedQuad q) {
        return q.materialInfo().lightEmission();
    }

    public static Direction quadDirection(BakedQuad q) {
        return q.direction();
    }

    public static TextureAtlasSprite quadSprite(BakedQuad q) {
        return q.materialInfo().sprite();
    }

    /**
     * BakedQuad.shade(): since 26.1 a quad that is not shaded by its own direction names the direction it is shaded as
     * instead. Old unshaded quads became quads shaded as facing up, which the game lights at full brightness, or 0.9 in
     * a level with constant ambient light, as it lit unshaded ones. So a quad with no other direction is shaded.
     */
    public static boolean quadShade(BakedQuad q) {
        return q.materialInfo().shadeDirectionOverride() == null;
    }

    /**
     * BakedQuad.vertices(): the four vertices as the old quad held them. The colour is white, the light none, as the
     * game's quads always held them. The normal is the face's normal, computed from the corners as Forge's quad baking
     * did; quads baked by the vanilla game before 26.1 left it zero.
     */
    public static int[] quadVertices(BakedQuad q) {
        int[] v = new int[4 * INTS];
        Vector3f a = new Vector3f(q.position3()).sub(q.position1());
        Vector3f n = new Vector3f(q.position2()).sub(q.position0()).cross(a);
        int normal = n.lengthSquared() == 0 ? 0 : packNormal(n.normalize());
        for (int i = 0; i < 4; i++) {
            Vector3fc p = q.position(i);
            long uv = q.packedUV(i);
            int o = i * INTS;
            v[o] = Float.floatToRawIntBits(p.x());
            v[o + 1] = Float.floatToRawIntBits(p.y());
            v[o + 2] = Float.floatToRawIntBits(p.z());
            v[o + 3] = -1;
            v[o + 4] = Float.floatToRawIntBits(UVPair.unpackU(uv));
            v[o + 5] = Float.floatToRawIntBits(UVPair.unpackV(uv));
            v[o + 6] = 0;
            v[o + 7] = normal;
        }
        return v;
    }

    private static int packNormal(Vector3f n) {
        return (byte) Math.round(n.x() * 127.0F) & 0xFF | ((byte) Math.round(n.y() * 127.0F) & 0xFF) << 8 | ((byte) Math.round(n.z() * 127.0F) & 0xFF) << 16;
    }

    /**
     * new BakedQuad(vertices, tint, direction, sprite, shade): positions and texture coordinates are taken from the
     * array; a colour, light or normal in it has no place in a 26.4 quad and is dropped (the game's quads had white, no
     * light and their face's normal there). The material is the sprite, its transparency deciding the layer, as the
     * game's own baking decides it; an unshaded quad is shaded as facing up (see {@link #quadShade}); it emits no light.
     */
    public static BakedQuad newQuad(int[] vertices, int tintIndex, Direction direction, TextureAtlasSprite sprite, boolean shade) {
        Vector3fc[] p = new Vector3fc[4];
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            int o = i * INTS;
            p[i] = new Vector3f(Float.intBitsToFloat(vertices[o]), Float.intBitsToFloat(vertices[o + 1]), Float.intBitsToFloat(vertices[o + 2]));
            uv[i] = UVPair.pack(Float.intBitsToFloat(vertices[o + 4]), Float.intBitsToFloat(vertices[o + 5]));
        }
        BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.transparency(), tintIndex,
                shade ? null : Direction.UP, 0);
        return new BakedQuad(p[0], p[1], p[2], p[3], uv[0], uv[1], uv[2], uv[3], direction, info);
    }
}
