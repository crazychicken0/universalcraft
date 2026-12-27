package dev.universalcraft.shim;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/** The copy for 26.4, with the names a mod's methods have after translation to 26.4. See the 1.21.10 copy. */
public abstract class ClientOldArrowRenderer<T extends AbstractArrow> extends ArrowRenderer<T, ClientOldArrowRenderer.State> {
    protected ClientOldArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends ArrowRenderState {
        public Entity entity;
    }

    /** getTextureLocation(entity) */
    public abstract Identifier getTextureLocation(Entity entity);

    @Override
    protected Identifier getTextureLocation(State state) {
        return getTextureLocation(state.entity);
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
