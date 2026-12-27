package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.ULevel;
import net.minecraft.server.level.WorldGenRegion;
import org.spongepowered.asm.mixin.Mixin;

/** WorldGenRegion is a ULevel handle. */
@Mixin(WorldGenRegion.class)
abstract class U1RegionHandle implements ULevel {
}
