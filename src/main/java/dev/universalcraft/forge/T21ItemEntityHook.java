package dev.universalcraft.forge;

/** tinkers21: Forge's ItemEntity.lifespan, the age at which a dropped item despawns (T21ItemEntityMixin). */
public interface T21ItemEntityHook {
    int universalcraft$lifespan();

    void universalcraft$lifespan(int ticks);
}