package net.minecraftforge.client;

import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Forge's set of chunk render types a block model draws in. On 26.4 those are the three moving-block render types
 * (solid, cutout, translucent). {@link #MATERIAL} holds the null type: "every quad, each in the layer its texture
 * needs", which is how 26.4 sorts quads and stands in for Forge's default of the block's registered layer.
 */
public final class ChunkRenderTypeSet implements Iterable<RenderType> {
    public static final ChunkRenderTypeSet MATERIAL = new ChunkRenderTypeSet(java.util.Collections.singletonList(null));
    private static final ChunkRenderTypeSet NONE = new ChunkRenderTypeSet(List.of());

    private final List<RenderType> types;

    private ChunkRenderTypeSet(List<RenderType> types) {
        this.types = types;
    }

    public static ChunkRenderTypeSet none() {
        return NONE;
    }

    /** All three layers of 26.4. */
    public static ChunkRenderTypeSet all() {
        return of(dev.universalcraft.models.ModelsRenderTypes.chunkTypes());
    }

    public static ChunkRenderTypeSet of(RenderType... types) {
        return of(List.of(types));
    }

    public static ChunkRenderTypeSet of(Collection<RenderType> types) {
        return new ChunkRenderTypeSet(new ArrayList<>(new LinkedHashSet<>(types)));
    }

    public static ChunkRenderTypeSet union(ChunkRenderTypeSet... sets) {
        Set<RenderType> all = new LinkedHashSet<>();
        for (ChunkRenderTypeSet s : sets) all.addAll(s.types);
        return new ChunkRenderTypeSet(new ArrayList<>(all));
    }

    public static ChunkRenderTypeSet union(Collection<ChunkRenderTypeSet> sets) {
        return union(sets.toArray(ChunkRenderTypeSet[]::new));
    }

    public static ChunkRenderTypeSet intersection(ChunkRenderTypeSet... sets) {
        if (sets.length == 0) return NONE;
        List<RenderType> out = new ArrayList<>(sets[0].types);
        for (ChunkRenderTypeSet s : sets) out.retainAll(s.types);
        return new ChunkRenderTypeSet(out);
    }

    public boolean isEmpty() {
        return types.isEmpty();
    }

    public boolean contains(RenderType type) {
        return types.contains(type);
    }

    public List<RenderType> asList() {
        return java.util.Collections.unmodifiableList(types);
    }

    @Override
    public Iterator<RenderType> iterator() {
        return asList().iterator();
    }
}
