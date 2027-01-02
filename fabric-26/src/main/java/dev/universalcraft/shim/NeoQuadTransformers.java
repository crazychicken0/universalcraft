package dev.universalcraft.shim;

import com.mojang.math.Transformation;

/** NeoForge's QuadTransformers, for {@link NeoQuadTransformer}: none of them can change a 26.4 quad. */
public final class NeoQuadTransformers {
    private NeoQuadTransformers() { }

    public static NeoQuadTransformer empty() {
        return NeoQuadTransformer.NONE;
    }

    public static NeoQuadTransformer applying(Transformation transformation) {
        return NeoQuadTransformer.NONE;
    }

    public static NeoQuadTransformer applyingLightmap(int light) {
        return NeoQuadTransformer.NONE;
    }

    public static NeoQuadTransformer settingEmissivity(int emissivity) {
        return NeoQuadTransformer.NONE;
    }

    public static NeoQuadTransformer settingMaxEmissivity() {
        return NeoQuadTransformer.NONE;
    }
}
