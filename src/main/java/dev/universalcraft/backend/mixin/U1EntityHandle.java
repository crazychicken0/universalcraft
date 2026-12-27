package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.UEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Entity is a UEntity handle. */
@Mixin(Entity.class)
abstract class U1EntityHandle implements UEntity {
}
