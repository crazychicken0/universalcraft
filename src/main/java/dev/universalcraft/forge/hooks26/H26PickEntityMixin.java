package dev.universalcraft.forge.hooks26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's pick block on an entity asked getPickedResult; the game picks on the server, so ask it there. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class H26PickEntityMixin {
    @WrapOperation(method = "handlePickItemFromEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPickResult()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack universalcraft$forgePick(Entity entity, Operation<ItemStack> original) {
        if (!H26Hooks.overridesPickedResult(entity.getClass())) return original.call(entity);
        return ((H26Hooks.EntityHooks) entity).getPickedResult(new EntityHitResult(entity));
    }
}
