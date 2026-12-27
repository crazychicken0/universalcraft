package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Swim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's Swim behaviour (brain mobs' FloatGoal) also swam in any fluid type the mob can swim in, past its jump threshold. */
@Mixin(Swim.class)
abstract class Fluids2SwimBehaviorMixin {
    @ModifyReturnValue(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;)Z", at = @At("RETURN"))
    private boolean universalcraft$swimInForgeFluid(boolean swims, @Local(argsOnly = true) Mob mob) {
        return swims || ForgeEntityFluids.floatsIn(mob);
    }
}
