package dev.universalcraft.world.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface ArrowAccess {
    @Invoker("isInGround") boolean universalcraft$inGround();
    @Invoker("setInGround") void universalcraft$setInGround(boolean value);
    @Accessor("baseDamage") double universalcraft$baseDamage();
}
