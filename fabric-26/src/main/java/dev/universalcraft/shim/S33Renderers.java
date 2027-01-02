package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A mod's renderer is made while resources load, where one that throws would fail the whole load and leave a black
 * window. Such a renderer is logged and replaced by one that draws nothing.
 */
public final class S33Renderers {
    private static final Set<String> MISSING_ENTITY = ConcurrentHashMap.newKeySet();

    /** The context the latest entity renderer was made from: what layers that now ask for one are handed. */
    static volatile EntityRendererProvider.Context making;

    private S33Renderers() {
    }

    public static <T extends Entity> EntityRenderer<T, ?> entity(Identifier id, EntityRendererProvider<T> provider,
            EntityRendererProvider.Context context) {
        try {
            ClientOldModels.capture(context);
            making = context;
            EntityRenderer<T, ?> made = provider.create(context);
            if (made == null) {
                missingEntity(id);
                return new NoopRenderer<>(context);
            }
            return made;
        } catch (Throwable t) {
            failed("entity", id, t);
            return new NoopRenderer<>(context);
        }
    }

    /** Logs once when an entity type has no renderer at runtime, so the game draws nothing instead of crashing. */
    public static void missingEntity(EntityType<?> type) {
        missingEntity(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    private static void missingEntity(Identifier id) {
        String key = String.valueOf(id);
        if (MISSING_ENTITY.add(key)) {
            LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: no entity renderer is available for {}; "
                    + "nothing is drawn for it (logged once)", key);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockEntityRenderer<?, ?> blockEntity(Identifier id, BlockEntityRendererProvider provider,
            BlockEntityRendererProvider.Context context) {
        try {
            BlockEntityRenderer<?, ?> made = provider.create(context);
            // A mod that extends the old sign renderer without drawing anything itself gets the game's board and text.
            if (made instanceof V38SignRenderer old && !old.universalcraft$drawsItself()) {
                BlockEntityRenderer<?, ?> sign = plainSign(id, context);
                if (sign != null) return sign;
            }
            return made;
        } catch (Throwable t) {
            failed("block entity", id, t);
            BlockEntityRenderer<?, ?> sign = plainSign(id, context);
            return sign != null ? sign : new Nothing<BlockEntity>();
        }
    }

    /**
     * A mod's sign renderer of 1.20 builds on the old sign renderer, which is gone. Rather than leaving its signs
     * invisible (they have no block model), the game's own sign renderer draws them, with their text, and the log says so.
     */
    private static BlockEntityRenderer<?, ?> plainSign(Identifier id, BlockEntityRendererProvider.Context context) {
        BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(id);
        if (type == null) return null;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!type.isValid(block.defaultBlockState())) continue;
            if (block instanceof StandingSignBlock || block instanceof WallSignBlock) {
                LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: signs of {} are drawn with the board of the game's sign of the same wood", id);
                return new V37Signs.Standing(context);
            }
            if (block instanceof CeilingHangingSignBlock || block instanceof WallHangingSignBlock) {
                LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: signs of {} are drawn with the board of the game's sign of the same wood", id);
                return new V37Signs.Hanging(context);
            }
        }
        return null;
    }

    private static void failed(String kind, Identifier id, Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) if (c instanceof OutOfMemoryError e) throw e;
        LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: the {} renderer of {} could not be made; "
                + "nothing is drawn for it", kind, id, t);
    }

    private static final class Nothing<T extends BlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {
        @Override
        public BlockEntityRenderState createRenderState() {
            return new BlockEntityRenderState();
        }

        @Override
        public void submit(BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        }
    }
}