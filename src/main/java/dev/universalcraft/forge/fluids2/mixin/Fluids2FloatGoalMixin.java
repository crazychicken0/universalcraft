package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's FloatGoal also floated a mob in any fluid type it can swim in, deeper than its jump threshold. */
@Mixin(FloatGoal.class)
abstract class Fluids2FloatGoalMixin {
    @Shadow @Final private Mob mob;

    @ModifyReturnValue(method = "canUse", at = @At("RETURN"))
    private boolean universalcraft$floatInForgeFluid(boolean floats) {
        return floats || ForgeEntityFluids.floatsIn(mob);
    }
}
