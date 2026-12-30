package dev.universalcraft.mixin.neo26;

import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Brain.class)
public interface BrainMemoryInvoker {
    @Invoker("registerMemory")
    void universalcraft$registerMemory(MemoryModuleType<?> type);
}
