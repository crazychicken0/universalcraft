package dev.universalcraft.shim;

import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.data.ModelData;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelsSimpleBakedModelTest {
    @Test
    void translucentItemPassKeepsSolidToolPartsWhileBlockDrawsStillFilterByLayer() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // Mantle builds all tool parts with this group. A sprite-less quad uses the solid layer.
        var types = new RenderTypeGroup(RenderTypes.translucentMovingBlock(), ModelsForgeRenderTypes.ITEM_UNSORTED_TRANSLUCENT.get());
        var quad = new ModelsBakedQuad(new int[4 * ModelsVertices.STRIDE], -1, Direction.SOUTH, null, true);
        var model = new ModelsSimpleBakedModel(List.of(quad), Map.of(), false, false, false, null,
                ItemTransforms.NO_TRANSFORMS, ModelsItemOverrides.EMPTY, types);
        var random = RandomSource.create(42L);
        var sheet = model.getRenderTypes(null, true).getFirst();
        assertTrue(sheet.hasBlending());
        assertEquals(List.of(quad), model.getQuads(null, null, random, ModelData.EMPTY, sheet));

        var state = Blocks.STONE.defaultBlockState();
        assertEquals(List.of(quad), model.getQuads(state, null, random, ModelData.EMPTY, types.block()));
        assertTrue(model.getQuads(state, null, random, ModelData.EMPTY, RenderTypes.solidMovingBlock()).isEmpty());

        var inferred = new ModelsSimpleBakedModel(List.of(quad), Map.of(), false, false, false, null,
                ItemTransforms.NO_TRANSFORMS, ModelsItemOverrides.EMPTY);
        assertTrue(inferred.getQuads(state, null, random, ModelData.EMPTY, types.block()).isEmpty());
        assertEquals(List.of(quad), inferred.getQuads(state, null, random, ModelData.EMPTY, RenderTypes.solidMovingBlock()));
    }
}
