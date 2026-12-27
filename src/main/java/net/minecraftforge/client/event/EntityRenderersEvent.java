package net.minecraftforge.client.event;

import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Supplier;

/**
 * Forge's entity rendering registration, posted on each mod's bus while the client starts, before client setup
 * (ClientEventsBootstrap), as Forge posted it before the first resource load. Registrations go to Fabric API's
 * registries, which hand them to the game when it builds its renderers and model layers.
 */
public abstract class EntityRenderersEvent extends Event implements IModBusEvent {
    protected EntityRenderersEvent() {
    }

    public static class RegisterLayerDefinitions extends EntityRenderersEvent {
        public RegisterLayerDefinitions() {
        }

        public void registerLayerDefinition(ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
            EntityModelLayerRegistry.registerModelLayer(layer, supplier::get);
        }
    }

    public static class RegisterRenderers extends EntityRenderersEvent {
        public RegisterRenderers() {
        }

        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
            EntityRendererRegistry.register(type, provider);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T extends BlockEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, ?> provider) {
            BlockEntityRendererRegistry.register((BlockEntityType) type, (BlockEntityRendererProvider) provider);
        }
    }

    /**
     * Skull models for skull types of mods, posted by dev.universalcraft.shim.Client30Skulls once for each model set
     * the game makes skull models from (area client30).
     */
    public static class CreateSkullModels extends EntityRenderersEvent {
        private final com.google.common.collect.ImmutableMap.Builder<net.minecraft.world.level.block.SkullBlock.Type, net.minecraft.client.model.SkullModelBase> builder;
        private final net.minecraft.client.model.geom.EntityModelSet entityModelSet;

        public CreateSkullModels(com.google.common.collect.ImmutableMap.Builder<net.minecraft.world.level.block.SkullBlock.Type, net.minecraft.client.model.SkullModelBase> builder,
                net.minecraft.client.model.geom.EntityModelSet entityModelSet) {
            this.builder = builder;
            this.entityModelSet = entityModelSet;
        }

        public net.minecraft.client.model.geom.EntityModelSet getEntityModelSet() {
            return entityModelSet;
        }

        public void registerSkullModel(net.minecraft.world.level.block.SkullBlock.Type type, net.minecraft.client.model.SkullModelBase model) {
            builder.put(type, model);
        }
    }
}
