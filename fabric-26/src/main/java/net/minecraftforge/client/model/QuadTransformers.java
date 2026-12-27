// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client.model;

import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsVertices;
import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Forge's common quad changes. */
public final class QuadTransformers {
    private static final IQuadTransformer EMPTY = quad -> {
    };
    private static final IQuadTransformer[] EMISSIVE = new IQuadTransformer[16];

    static {
        for (int i = 0; i < 16; i++) EMISSIVE[i] = applyingLightmap(i, i);
    }

    private QuadTransformers() {}

    public static IQuadTransformer empty() {
        return EMPTY;
    }

    /** Moves positions by the transformation and turns normals with it. */
    public static IQuadTransformer applying(Transformation transform) {
        if (transform.equals(Transformation.IDENTITY)) return empty();
        Matrix4fc matrix = transform.getMatrix();
        Matrix3f normalMatrix = new Matrix3f(matrix).invert().transpose();
        return quad -> {
            int[] v = quad.getVertices();
            for (int i = 0; i < 4; i++) {
                int o = i * IQuadTransformer.STRIDE;
                Vector4f pos = matrix.transform(new Vector4f(Float.intBitsToFloat(v[o]), Float.intBitsToFloat(v[o + 1]), Float.intBitsToFloat(v[o + 2]), 1.0F));
                pos.div(pos.w);
                v[o] = Float.floatToRawIntBits(pos.x());
                v[o + 1] = Float.floatToRawIntBits(pos.y());
                v[o + 2] = Float.floatToRawIntBits(pos.z());
            }
            for (int i = 0; i < 4; i++) {
                if (!ModelsVertices.hasNormal(v, i)) continue;
                Vector3f n = normalMatrix.transform(new Vector3f(ModelsVertices.normal(v, i, 0), ModelsVertices.normal(v, i, 1), ModelsVertices.normal(v, i, 2)));
                n.normalize();
                int o = i * IQuadTransformer.STRIDE + IQuadTransformer.NORMAL;
                v[o] = (v[o] & 0xFF000000) | ModelsVertices.packNormal(n.x(), n.y(), n.z());
            }
        };
    }

    /** Sets every vertex's light to the packed value (block light in bits 4 to 7, sky light in bits 20 to 23). */
    public static IQuadTransformer applyingLightmap(int packedLight) {
        return quad -> {
            int[] v = quad.getVertices();
            for (int i = 0; i < 4; i++) v[i * IQuadTransformer.STRIDE + IQuadTransformer.UV2] = packedLight;
        };
    }

    public static IQuadTransformer applyingLightmap(int blockLight, int skyLight) {
        return applyingLightmap(blockLight << 4 | skyLight << 20);
    }

    /** The quad is drawn at least this bright (0 to 15) whatever the light around it. */
    public static IQuadTransformer settingEmissivity(int emissivity) {
        if (emissivity < 0 || emissivity >= 16) throw new IllegalArgumentException("Emissivity must be between 0 and 15.");
        return EMISSIVE[emissivity];
    }

    public static IQuadTransformer settingMaxEmissivity() {
        return EMISSIVE[15];
    }

    /** Sets every vertex's colour; {@code color} is 0xAARRGGBB. */
    public static IQuadTransformer applyingColor(int color) {
        int fixed = ModelsVertices.abgr(color);
        return quad -> {
            int[] v = quad.getVertices();
            for (int i = 0; i < 4; i++) v[i * IQuadTransformer.STRIDE + IQuadTransformer.COLOR] = fixed;
        };
    }

    public static IQuadTransformer applyingColor(int red, int green, int blue) {
        return applyingColor(255, red, green, blue);
    }

    public static IQuadTransformer applyingColor(int alpha, int red, int green, int blue) {
        return applyingColor(alpha << 24 | red << 16 | green << 8 | blue);
    }
}
