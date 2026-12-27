package net.minecraftforge.client.model;

import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsVertices;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Forge's change to quads: works on the old vertex data, 8 ints a vertex. */
@FunctionalInterface
public interface IQuadTransformer {
    int STRIDE = ModelsVertices.STRIDE;
    int POSITION = ModelsVertices.POSITION;
    int COLOR = ModelsVertices.COLOR;
    int UV0 = ModelsVertices.UV0;
    int UV1 = -1;
    int UV2 = ModelsVertices.UV2;
    int NORMAL = ModelsVertices.NORMAL;

    void processInPlace(ModelsBakedQuad quad);

    default void processInPlace(List<ModelsBakedQuad> quads) {
        for (ModelsBakedQuad q : quads) processInPlace(q);
    }

    default ModelsBakedQuad process(ModelsBakedQuad quad) {
        ModelsBakedQuad copy = copy(quad);
        processInPlace(copy);
        return copy;
    }

    default List<ModelsBakedQuad> process(List<ModelsBakedQuad> quads) {
        List<ModelsBakedQuad> out = new ArrayList<>(quads.size());
        for (ModelsBakedQuad q : quads) out.add(process(q));
        return out;
    }

    default IQuadTransformer andThen(IQuadTransformer other) {
        return quad -> {
            processInPlace(quad);
            other.processInPlace(quad);
        };
    }

    private static ModelsBakedQuad copy(ModelsBakedQuad q) {
        int[] v = q.getVertices();
        return new ModelsBakedQuad(Arrays.copyOf(v, v.length), q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade(), q.hasAmbientOcclusion());
    }
}
