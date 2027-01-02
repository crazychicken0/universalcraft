package dev.universalcraft.models;

import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsModelStates;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The geometry of a model file read by one of Forge's loaders. Baking bakes the old model; 26.4 gets its quads without
 * model data, as Forge's item and fallback paths drew it, and this remembers which old model the quads came from, so
 * that {@link ModelsBlockModel26} can draw the old model itself, with the block entity's model data.
 */
public record ModelsGeometry26(Identifier id) implements UnbakedGeometry {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Map<QuadCollection, ModelsBakedModel> LEGACY = Collections.synchronizedMap(new WeakHashMap<>());

    /** The old model whose quads these are, or null. */
    static ModelsBakedModel legacy(QuadCollection quads) {
        return LEGACY.get(quads);
    }

    @Override
    public QuadCollection bake(TextureSlots slots, ModelBaker baker, ModelState state, ModelDebugName name) {
        ModelsBakedModel baked;
        try {
            ModelsUnbakedModel model = ModelsLegacyModels.resolved(id);
            ModelsBaker26 legacyBaker = new ModelsBaker26(baker, name);
            baked = model.bake(legacyBaker, legacyBaker.getModelTextureGetter(), ModelsModelStates.of(state), id);
        } catch (RuntimeException e) {
            LOG.error("Could not bake model {} as its mod expects", id, e);
            return collect(baker);
        } catch (LinkageError e) {
            // The mod's model code names something this game lacks. Thrown on, it would fail the whole resource load.
            LOG.error("Could not bake model {}: its mod needs something Minecraft 26.4 does not have: {}", id, e.toString());
            return collect(baker);
        }
        if (baked == null) return QuadCollection.EMPTY;
        if (state.transformation().equals(Transformation.IDENTITY)) ModelsLegacyModels.baked(id, baked);
        QuadCollection.Builder out = new QuadCollection.Builder();
        boolean any = false;
        Identifier atlas = null;
        for (Direction side : sides()) {
            List<ModelsBakedQuad> quads;
            try {
                quads = baked.getQuads(null, side, RandomSource.create(42L));
            } catch (RuntimeException e) {
                // Some models only answer with a block state; 26.4 asks without.
                quads = List.of();
            } catch (LinkageError e) {
                LOG.error("Could not draw model {}: its mod needs something Minecraft 26.4 does not have: {}", id, e.toString());
                return collect(baker);
            }
            for (ModelsBakedQuad q : quads) {
                // 26.4 bakes an item from one atlas and fails the model for a second one (a bucket: its own texture and
                // the fluid's). These quads are only what the game keeps; the old model itself draws all of them.
                if (atlas == null) atlas = q.getSprite().atlasLocation();
                else if (!atlas.equals(q.getSprite().atlasLocation())) continue;
                if (side == null) out.addUnculledFace(ModelsEmit.toVanilla(q));
                else out.addCulledFace(side, ModelsEmit.toVanilla(q));
                any = true;
            }
        }
        // A model that only draws with a block state has no quads here, and its particle icon may be unset.
        if (!any) {
            net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = null;
            try {
                sprite = baked.getParticleIcon();
            } catch (RuntimeException e) {
                // Some ask the game for another block's model, which is not there while models are still baking.
            }
            if (sprite == null) sprite = collect(baker).getAll().getFirst().materialInfo().sprite();
            out.addUnculledFace(ModelsEmit.placeholder(sprite));
        }
        QuadCollection quads = out.build();
        LEGACY.put(quads, baked);
        return quads;
    }

    private static QuadCollection collect(ModelBaker baker) {
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Direction side : sides()) {
            for (var q : baker.missingBlockModelPart().getQuads(side)) {
                if (side == null) out.addUnculledFace(q);
                else out.addCulledFace(side, q);
            }
        }
        return out.build();
    }

    private static Direction[] sides() {
        Direction[] all = Direction.values();
        Direction[] out = new Direction[all.length + 1];
        System.arraycopy(all, 0, out, 0, all.length);
        return out;
    }
}
