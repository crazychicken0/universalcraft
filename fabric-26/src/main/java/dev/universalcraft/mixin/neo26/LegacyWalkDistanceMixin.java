package dev.universalcraft.mixin.neo26;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Older entities still copy these animation counters during tick; 26.4 removed them from Entity. */
@Mixin(Entity.class)
public abstract class LegacyWalkDistanceMixin {
    public float walkDist;
    public float walkDistO;
}
