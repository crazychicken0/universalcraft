package dev.universalcraft.models;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.client.mixin.ItemStackRenderStateAccess;
import dev.universalcraft.client.mixin.LayerRenderStateAccess;
import dev.universalcraft.shim.ClientColors;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsItemOverrides;
import net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import it.unimi.dsi.fastutil.ints.IntList;

import java.util.ArrayList;
import java.util.List;

/**
 * Block and item models as old baked models, for the renderer classes of before 26.1 (dev.universalcraft.shim.Client*).
 * A model of a Forge loader is the mod's own old model, so what it answers is exactly what it answered on Forge. A
 * game model is looked at through what 26.4 makes of it: a block state model's parts, or the layers an item stack
 * resolves to.
 */
public final class ClientModels26 {
    private ClientModels26() {}

    /** The block state's model: the old model itself when the state is drawn by one old model, else the game's. */
    public static ModelsBakedModel blockModel(BlockState state) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        if (model instanceof ModelsBlockModel26) {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(42L), parts);
            if (parts.size() == 1) {
                ModelsBakedModel legacy = ModelsBlockModel26.legacy(parts.getFirst());
                if (legacy != null) return legacy;
            }
        }
        return ModelsEmit.from26(model);
    }

    /** The block state models loaded now, or null before the first load. */
    public static Object blockModelSet() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getModelManager() == null) return null;
        try {
            return mc.getModelManager().getBlockStateModelSet();
        } catch (NullPointerException notYet) { // start34: it insists on models, "not yet initialized" during the first load
            return null;
        }
    }

    /** One more than the highest tint index any quad of any of the block's state models uses (0 if none is tinted). */
    public static int tintCount(net.minecraft.world.level.block.Block block) {
        if (blockModelSet() == null) return 0;
        int max = -1;
        List<BlockStateModelPart> parts = new ArrayList<>();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            parts.clear();
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(42L), parts);
            for (BlockStateModelPart part : parts) {
                ModelsBakedModel legacy = ModelsBlockModel26.legacy(part);
                for (Direction side : SIDES_AND_NULL) {
                    if (legacy != null) {
                        for (ModelsBakedQuad q : legacy.getQuads(state, side, RandomSource.create(42L), ModelData.EMPTY, null)) max = Math.max(max, q.getTintIndex());
                    } else {
                        for (BakedQuad q : part.getQuads(side)) max = Math.max(max, q.materialInfo().tintIndex());
                    }
                }
            }
        }
        return max + 1;
    }

    private static final Direction[] SIDES_AND_NULL = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /** The model data a block entity hands its block's model (Forge's level.getModelData(pos)). */
    public static ModelData modelData(BlockAndTintGetter level, BlockPos pos) {
        Object data = level instanceof FabricBlockGetter v ? v.getBlockEntityRenderData(pos) : null;
        return data instanceof ModelData d ? d : ModelData.EMPTY;
    }

    /** The stack's model, with its overrides resolved if asked (ItemRenderer.getModel) or not (ItemModelShaper). */
    public static ModelsBakedModel itemModel(ItemStack stack, Level level, LivingEntity entity, int seed, boolean overrides) {
        Identifier id = stack.get(DataComponents.ITEM_MODEL);
        ItemModel model = id == null ? null : Minecraft.getInstance().getModelManager().getItemModel(id);
        if (model instanceof ModelsItemModel26 legacy) {
            ModelsBakedModel base = ModelsLegacyModels.baked(legacy.model());
            if (base != null) {
                if (!overrides) return base;
                ModelsBakedModel resolved = base.getOverrides().resolve(base, stack, level instanceof ClientLevel c ? c : null, entity, seed);
                return resolved != null ? resolved : base;
            }
        }
        return new FromItem(stack.copy(), level, entity, seed);
    }

    /** Whether a model is one {@link #itemModel} made of the game's model for this stack. */
    public static boolean isStacksOwn(ModelsBakedModel model, ItemStack stack) {
        return model instanceof FromItem f && ItemStack.isSameItemSameComponents(f.stack, stack);
    }

    /** Resolves the stack as 26.4 draws it, for a stand-alone item (no holder). */
    public static void resolve(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, boolean leftHand) {
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, Minecraft.getInstance().level, null, 0);
    }

    /**
     * The colour of a tinted quad of an item model (ItemColors.getColor(stack, index)): a colour a mod registered for
     * the item the old way; else, for the game's model, the tint 26.4 resolved for that index; else white.
     */
    public static int itemTint(ModelsBakedModel model, ItemStack stack, int index) {
        if (ClientColors.hasItemColor(stack.getItem())) return ClientColors.itemColor(stack, index);
        if (model instanceof FromItem f) return f.tint(index);
        return -1;
    }

    /** The game's model of an item stack, as the layers 26.4 resolves it to. */
    private static final class FromItem implements ModelsBakedModel {
        final ItemStack stack;
        private final Level level;
        private final LivingEntity entity;
        private final int seed;
        private ItemStackRenderState resolved;

        FromItem(ItemStack stack, Level level, LivingEntity entity, int seed) {
            this.stack = stack;
            this.level = level;
            this.entity = entity;
            this.seed = seed;
        }

        private ItemStackRenderState state(ItemDisplayContext context) {
            ItemStackRenderState state = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, level, entity, seed);
            return state;
        }

        private synchronized ItemStackRenderState resolved() {
            if (resolved == null) resolved = state(ItemDisplayContext.NONE);
            return resolved;
        }

        private List<LayerRenderStateAccess> layers(ItemStackRenderState state) {
            ItemStackRenderStateAccess s = (ItemStackRenderStateAccess) state;
            List<LayerRenderStateAccess> out = new ArrayList<>();
            for (int i = 0; i < s.universalcraft$activeLayerCount(); i++) out.add((LayerRenderStateAccess) s.universalcraft$layers()[i]);
            return out;
        }

        int tint(int index) {
            for (LayerRenderStateAccess layer : layers(resolved())) {
                IntList tints = ((ItemStackRenderState.LayerRenderState) layer).tintLayers();
                if (index >= 0 && index < tints.size()) return tints.getInt(index);
            }
            return -1;
        }

        /** Every quad of every layer; an item is drawn from all sides, so they are all unculled. */
        @Override
        public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            if (side != null) return List.of();
            List<ModelsBakedQuad> out = new ArrayList<>();
            for (LayerRenderStateAccess layer : layers(resolved())) {
                ItemQuads quads = layer.universalcraft$quads();
                if (quads != null) for (BakedQuad q : quads.all()) out.add(ModelsEmit.fromVanilla(q));
            }
            return out;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public boolean isGui3d() {
            return resolved().usesBlockLight();
        }

        @Override
        public boolean usesBlockLight() {
            return resolved().usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            Material.Baked m = resolved().pickParticleMaterial(RandomSource.create(42L));
            return m != null ? m.sprite() : Minecraft.getInstance().getAtlasManager().get(
                    new net.minecraft.client.resources.model.sprite.SpriteId(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS,
                            net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()));
        }

        @Override
        public ItemTransforms getTransforms() {
            return ItemTransforms.NO_TRANSFORMS;
        }

        @Override
        public ModelsItemOverrides getOverrides() {
            return ModelsItemOverrides.EMPTY;
        }

        /**
         * The display transform 26.4 resolves for the context: the first layer's transform and its local transform.
         * The local transform holds the centring the old renderer did itself after this, so that is undone here.
         */
        @Override
        public ModelsBakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
            List<LayerRenderStateAccess> layers = layers(state(context));
            if (!layers.isEmpty()) {
                LayerRenderStateAccess layer = layers.getFirst();
                layer.universalcraft$itemTransform().apply(leftHand, poseStack.last());
                poseStack.last().mulPose(layer.universalcraft$localTransform());
                poseStack.translate(0.5F, 0.5F, 0.5F);
            }
            return this;
        }
    }
}
