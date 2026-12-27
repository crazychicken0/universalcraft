package dev.universalcraft.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;

/** tinkers40: 1.20.1's ArmorStand.brokenByPlayer and brokenByAnything, added to every stand (T40ArmorStandMixin). */
public interface T40ArmorStandHook {
    void universalcraft$brokenByPlayer(DamageSource source);

    void universalcraft$brokenByAnything(ServerLevel level, DamageSource source);
}
