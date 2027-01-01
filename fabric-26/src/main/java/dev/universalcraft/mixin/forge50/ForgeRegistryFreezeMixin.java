package dev.universalcraft.mixin.forge50;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.universalcraft.shim.Forge50Calls;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import org.spongepowered.asm.mixin.Mixin;

/** If a mod exits early after reopening a registry, vanilla may be the next caller of freeze. */
@Mixin(MappedRegistry.class)
abstract class ForgeRegistryFreezeMixin<T> {
    @WrapMethod(method = "freeze")
    @SuppressWarnings("unchecked")
    private Registry<T> uc$finishReopenedRegistry(Operation<Registry<T>> original) {
        return Forge50Calls.closeReopened((MappedRegistry<T>) (Object) this, () -> original.call());
    }
}
