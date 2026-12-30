package dev.universalcraft.mixin.neo26;

import dev.universalcraft.shim.NeoCalls;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
abstract class VillagerBrainMixin {
    @Inject(method = "makeBrain", at = @At("RETURN"))
    private void universalcraft$registerLegacyMemories(Brain.Packed packed,
            CallbackInfoReturnable<Brain<Villager>> callback) {
        Brain<Villager> brain = callback.getReturnValue();
        for (MemoryModuleType<?> type : NeoCalls.villagerMemoryTypes()) {
            ((BrainMemoryInvoker) (Object) brain).universalcraft$registerMemory(type);
        }
    }
}
