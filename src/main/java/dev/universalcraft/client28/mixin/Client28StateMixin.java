package dev.universalcraft.client28.mixin;

import dev.universalcraft.shim.ClientRenderStates;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives every entity render state the entity and partial tick it was made from; see {@link ClientRenderStates}. */
@Mixin(EntityRenderState.class)
public abstract class Client28StateMixin implements ClientRenderStates.Holder {
    @Unique
    private Entity universalcraft$entity;
    @Unique
    private float universalcraft$partialTick;

    @Override
    public Entity universalcraft$entity() {
        return universalcraft$entity;
    }

    @Override
    public float universalcraft$partialTick() {
        return universalcraft$partialTick;
    }

    @Override
    public void universalcraft$extractedFrom(Entity entity, float partialTick) {
        universalcraft$entity = entity;
        universalcraft$partialTick = partialTick;
    }
}
