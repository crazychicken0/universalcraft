package dev.universalcraft.shim;

import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;

/** tinkers11: the old SpawnPlacements.Type enum's constants, now SpawnPlacementTypes' (rules in tinkers11.rules). */
public final class T11Spawns {
    private T11Spawns() { }

    public static SpawnPlacementType onGround() { return SpawnPlacementTypes.ON_GROUND; }
    public static SpawnPlacementType inWater() { return SpawnPlacementTypes.IN_WATER; }
    public static SpawnPlacementType noRestrictions() { return SpawnPlacementTypes.NO_RESTRICTIONS; }
    public static SpawnPlacementType inLava() { return SpawnPlacementTypes.IN_LAVA; }
}
