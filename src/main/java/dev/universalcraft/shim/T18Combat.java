package dev.universalcraft.shim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;

/** tinkers18: what 1.20.1 melee code reads (tinkers18.rules). */
public final class T18Combat {
    private T18Combat() {
    }

    /**
     * 1.20.1 walkDist grew each tick by 0.6 times the horizontal movement, and mods read walkDist - walkDistO, that
     * tick's share. walkDist is that share here and walkDistO zero.
     */
    public static float walkDist(Entity entity) {
        return (float) (entity.getKnownMovement().horizontalDistance() * 0.6);
    }

    public static float walkDistO(Entity entity) {
        return 0;
    }

    public static double entityReach(Player player) {
        return player.entityInteractionRange();
    }

    /** Forge's PartEntity.getParent(): the game's only multipart entity is the ender dragon. */
    public static Entity partParent(EnderDragonPart part) {
        return part.parentMob;
    }
}
