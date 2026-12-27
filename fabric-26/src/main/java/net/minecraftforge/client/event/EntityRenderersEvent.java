package net.minecraftforge.client.event;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Supplier;

/**
 * The copy for 26.4, where entity and block entity renderers are client registries keyed by the type's name (Fabric
 * keeps them open while mods initialise, which is when this is posted), and model layers go to Fabric API's
 * ModelLayerRegistry. See the 1.21.10 copy.
 */
public abstract class EntityRenderersEvent extends Event implements IModBusEvent {
    protected EntityRenderersEvent() {
    }

    public static class RegisterLayerDefinitions extends EntityRenderersEvent {
        public RegisterLayerDefinitions() {
        }

        public void registerLayerDefinition(ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
            ModelLayerRegistry.registerModelLayer(layer, supplier::get);
        }
    }

    public static class RegisterRenderers extends EntityRenderersEvent {
        public RegisterRenderers() {
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            // A registry takes each value once, and a mod may give one provider to several types.
            EntityRendererProvider<T> own = context -> dev.universalcraft.shim.S33Renderers.entity(id, provider, context);
            Registry.register((Registry) BuiltInClientRegistries.ENTITY_RENDERER, ResourceKey.create(ClientRegistries.ENTITY_RENDERER, id), own);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T extends BlockEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, ?> provider) {
            Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            BlockEntityRendererProvider raw = provider;
            BlockEntityRendererProvider own = context -> dev.universalcraft.shim.S33Renderers.blockEntity(id, raw, context);
            Registry.register((Registry) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, id), own);
        }
    }

    /** Skull models for skull types of mods (area client30). See the 1.21.10 copy. */
    public static class CreateSkullModels extends EntityRenderersEvent {
        private final com.google.common.collect.ImmutableMap.Builder<net.minecraft.world.level.block.SkullBlock.Type, net.minecraft.client.model.object.skull.SkullModelBase> builder;
        private final net.minecraft.client.model.geom.EntityModelSet entityModelSet;

        public CreateSkullModels(com.google.common.collect.ImmutableMap.Builder<net.minecraft.world.level.block.SkullBlock.Type, net.minecraft.client.model.object.skull.SkullModelBase> builder,
                net.minecraft.client.model.geom.EntityModelSet entityModelSet) {
            this.builder = builder;
            this.entityModelSet = entityModelSet;
        }

        public net.minecraft.client.model.geom.EntityModelSet getEntityModelSet() {
            return entityModelSet;
        }

        public void registerSkullModel(net.minecraft.world.level.block.SkullBlock.Type type, net.minecraft.client.model.object.skull.SkullModelBase model) {
            builder.put(type, model);
        }
    }
}
