package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import dev.universalcraft.backend.Griefing;
import net.minecraft.world.level.GameRules;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PitcherCropBlock;

@Mixin(PitcherCropBlock.class)
abstract class U1PitcherGriefMixin {
    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean universalcraft$mobGriefing(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original, @Local(argsOnly = true) Entity entity) {
        return Griefing.rule(rules, key, original, entity);
    }
}
