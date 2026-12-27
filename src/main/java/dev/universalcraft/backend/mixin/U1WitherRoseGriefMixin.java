package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import dev.universalcraft.backend.Griefing;
import net.minecraft.world.level.GameRules;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
abstract class U1WitherRoseGriefMixin {
    @WrapOperation(method = "createWitherRose", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean universalcraft$mobGriefing(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity killer) {
        return Griefing.rule(rules, key, original, killer);
    }
}
