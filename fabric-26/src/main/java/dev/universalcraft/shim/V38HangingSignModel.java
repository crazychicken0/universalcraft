package dev.universalcraft.shim;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** HangingSignRenderer.HangingSignModel of 1.20: board, plank and chains, with the parts a block state shows. */
public class V38HangingSignModel extends Model.Simple {
    public final ModelPart root;
    public final ModelPart plank;
    public final ModelPart vChains;
    public final ModelPart normalChains;

    public V38HangingSignModel(ModelPart part) {
        super(part, RenderTypes::entityCutout);
        root = part;
        plank = part.getChild("plank");
        normalChains = part.getChild("normalChains");
        vChains = part.getChild("vChains");
    }

    public void evaluateVisibleParts(BlockState state) {
        // A wall sign hangs from its plank; a ceiling sign attached to one point has its chains in a V.
        boolean ceiling = state.getBlock() instanceof CeilingHangingSignBlock;
        boolean meeting = ceiling && state.getValue(BlockStateProperties.ATTACHED);
        plank.visible = !ceiling;
        vChains.visible = meeting;
        normalChains.visible = !meeting;
    }
}
