package dev.universalcraft.shim;

import dev.universalcraft.models.ClientModels26;
import dev.universalcraft.models.NeoModelSwap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** BlockModelShaper of before 26.1 (rule "class" in client26-26.rules): block states' models, as old baked models. */
public class ClientBlockModelShaper {
    ClientBlockModelShaper() {
    }

    /** getBlockModel(state) */
    public ModelsBakedModel getBlockModel(BlockState state) {
        return ClientModels26.blockModel(state);
    }

    /** getParticleIcon(state) */
    public TextureAtlasSprite getParticleIcon(BlockState state) {
        return getBlockModel(state).getParticleIcon();
    }

    /** Forge's getTexture(state, level, pos): the particle texture by the block's model data. */
    public TextureAtlasSprite getTexture(BlockState state, Level level, BlockPos pos) {
        ModelsBakedModel model = getBlockModel(state);
        // On 26.4 only the client's level is a BlockAndTintGetter; that is the level old client code passed.
        if (!(level instanceof net.minecraft.client.renderer.block.BlockAndTintGetter getter)) return model.getParticleIcon();
        return model.getParticleIcon(model.getModelData(getter, pos, state, ClientModels26.modelData(getter, pos)));
    }

    public ModelManager getModelManager() {
        return Minecraft.getInstance().getModelManager();
    }

    /** BlockModelShaper.stateToModelLocation(Identifier, BlockState) used by mods swapping models by state. */
    public static Identifier stateToModelLocation(Identifier id, BlockState state) {
        return NeoModelSwap.locationFor(id, state);
    }
}
