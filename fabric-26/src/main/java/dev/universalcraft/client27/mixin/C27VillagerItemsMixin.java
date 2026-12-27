package dev.universalcraft.client27.mixin;

import dev.universalcraft.shim.C27Animals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items that mods added to the ones villagers pick up (see C27Animals). */
@Mixin(Villager.class)
abstract class C27VillagerItemsMixin {
    @Inject(method = "wantsToPickUp", at = @At("RETURN"), cancellable = true)
    private void universalcraft$modItems(ServerLevel level, ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() && C27Animals.villagerItems().contains(stack.getItem())
                && ((Villager) (Object) this).getInventory().canAddItem(stack)) {
            info.setReturnValue(true);
        }
    }
}