package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.ULevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** Level is a ULevel handle. */
@Mixin(Level.class)
abstract class U1LevelHandle implements ULevel {
}
