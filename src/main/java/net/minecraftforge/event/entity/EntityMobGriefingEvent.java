package net.minecraftforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;

/** May this entity change blocks: ALLOW or DENY overrides the mobGriefing rule. */
@Event.HasResult
public class EntityMobGriefingEvent extends EntityEvent {
    public EntityMobGriefingEvent(Entity entity) {
        super(entity);
    }
}