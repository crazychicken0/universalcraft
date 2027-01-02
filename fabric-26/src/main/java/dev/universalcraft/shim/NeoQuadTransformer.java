package dev.universalcraft.shim;

import java.util.List;

/**
 * NeoForge's IQuadTransformer, which rewrote a quad's vertex data where it lay. The transformations (emissivity,
 * lightmap, colour) do nothing here yet.
 */
public interface NeoQuadTransformer {
    int STRIDE = 8;
    int POSITION = 0;
    int COLOR = 3;
    int UV0 = 4;
    int UV1 = 5;
    int UV2 = 6;
    int NORMAL = 7;

    NeoQuadTransformer NONE = quad -> { };

    void processInPlace(ModelsBakedQuad quad);

    default void processInPlace(List<ModelsBakedQuad> quads) {
        quads.forEach(this::processInPlace);
    }

    default NeoQuadTransformer andThen(NeoQuadTransformer other) {
        return quad -> {
            processInPlace(quad);
            other.processInPlace(quad);
        };
    }
}
