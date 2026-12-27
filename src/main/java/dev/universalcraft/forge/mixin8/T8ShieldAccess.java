package dev.universalcraft.forge.mixin8;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Calls LivingEntity.blockUsingItem for T8ShieldMixin. 1.21.10. */
@Mixin(LivingEntity.class)
interface T8ShieldAccess {
    @Invoker("blockUsingItem")
    void universalcraft$blockUsingItem(ServerLevel level, LivingEntity attacker);
}