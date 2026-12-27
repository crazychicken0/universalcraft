package dev.universalcraft.shim;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/**
 * The entity a render state was extracted from, and the partial tick it was extracted at. Since 1.21.2 the game hands
 * renderers and their layers only the state; code written before then was handed the entity and the partial tick.
 * Client28StateMixin gives every state these two fields, and Client28StateEntityMixin fills them in
 * EntityRenderer.createRenderState(entity, partialTick), through which the game makes each entity's state for a frame.
 * A state made any other way has no entity.
 */
public final class ClientRenderStates {
    private ClientRenderStates() {
    }

    /** Implemented on EntityRenderState by Client28StateMixin. */
    public interface Holder {
        Entity universalcraft$entity();

        float universalcraft$partialTick();

        void universalcraft$extractedFrom(Entity entity, float partialTick);
    }

    /** The entity the state was made from, or null. */
    public static Entity entity(EntityRenderState state) {
        return state instanceof Holder h ? h.universalcraft$entity() : null;
    }

    /** The partial tick the state was made at (0 without an entity). */
    public static float partialTick(EntityRenderState state) {
        return state instanceof Holder h ? h.universalcraft$partialTick() : 0.0F;
    }
}
