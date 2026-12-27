package net.neoforged.neoforge.event.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** May this entity change blocks: starts as the mobGriefing rule; a listener may say otherwise. */
public class EntityMobGriefingEvent extends EntityEvent {
    private final boolean isMobGriefingEnabled;
    private boolean canGrief;

    public EntityMobGriefingEvent(ServerLevel level, Entity entity) {
        super(entity);
        this.isMobGriefingEnabled = dev.universalcraft.api.UEvents.host().mobGriefingRule((dev.universalcraft.api.ULevel) (Object) level);
        this.canGrief = isMobGriefingEnabled;
    }

    public boolean isMobGriefingEnabled() {
        return isMobGriefingEnabled;
    }

    public void setCanGrief(boolean canGrief) {
        this.canGrief = canGrief;
    }

    public boolean canGrief() {
        return canGrief;
    }
}