package dev.universalcraft.shim;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Forge's EntityType.Builder.setShouldReceiveVelocityUpdates. Forge made the type's trackDeltas answer the given value
 * instead of the game's list; Fabric API's alwaysUpdateVelocity does the same. Needs Fabric API.
 */
public final class OldEntityBuilders {
    private OldEntityBuilders() { }

    @SuppressWarnings("unchecked")
    public static <T extends Entity> EntityType.Builder<T> velocityUpdates(EntityType.Builder<T> builder, boolean value) {
        return ((FabricEntityType.Builder<T>) builder).alwaysUpdateVelocity(value);
    }
}
