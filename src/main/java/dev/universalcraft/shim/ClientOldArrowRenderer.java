package dev.universalcraft.shim;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;

/**
 * ArrowRenderer as it was before 1.21.2, for mod classes that extended it (rule "extend" in client26.rules). The game's
 * renderer still draws the arrow from the state it extracts; what the old one asked of its subclass, the texture of an
 * entity, is asked here with the entity the state was extracted from. Methods are declared under their intermediary
 * names: those a mod's methods have after translation.
 */
public abstract class ClientOldArrowRenderer<T extends AbstractArrow> extends ArrowRenderer<T, ClientOldArrowRenderer.State> {
    protected ClientOldArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** The state, with the arrow it was extracted from. */
    public static class State extends ArrowRenderState {
        public Entity entity;
    }

    /** getTextureLocation(entity), which every old arrow renderer had to answer. */
    public abstract ResourceLocation method_3931(Entity entity);

    @Override
    protected ResourceLocation getTextureLocation(State state) {
        return method_3931(state.entity);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
    }
}
