package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.universalcraft.backend.Griefing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The evoker is the goal's outer class, which it asks for its target before the rule. */
@Mixin(targets = "net.minecraft.world.entity.monster.Evoker$EvokerWololoSpellGoal")
abstract class U1EvokerGriefMixin {
    @WrapOperation(method = "canUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Evoker;getTarget()Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity universalcraft$evoker(Evoker evoker, Operation<LivingEntity> original, @Share("evoker") LocalRef<Evoker> self) {
        self.set(evoker);
        return original.call(evoker);
    }

    @WrapOperation(method = "canUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean universalcraft$mobGriefing(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original, @Share("evoker") LocalRef<Evoker> self) {
        return Griefing.rule(rules, key, original, self.get());
    }
}