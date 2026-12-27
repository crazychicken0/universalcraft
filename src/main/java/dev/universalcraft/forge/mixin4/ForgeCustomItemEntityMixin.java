package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's hasCustomEntity and createEntity (ForgeInternalHandler.onEntityJoinWorld): a plain item entity joining the
 * world (ServerLevel.addEntity, where Forge posts EntityJoinLevelEvent) is replaced by the item's own entity, which joins on the next task the server runs.
 */
@Mixin(ServerLevel.class)
abstract class ForgeCustomItemEntityMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void universalcraft$customEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity.getClass() != ItemEntity.class) return;
        ItemStack stack = ((ItemEntity) entity).getItem();
        if (stack.isEmpty()) return;
        ForgeItemHooks.ItemAccess item = ForgeItemHooks.item(stack.getItem());
        if (!item.hasCustomEntity(stack)) return;
        ServerLevel level = (ServerLevel) (Object) this;
        Entity replacement = item.createEntity(level, entity, stack);
        if (replacement == null) return;
        entity.discard();
        level.getServer().schedule(new TickTask(0, () -> level.addFreshEntity(replacement)));
        cir.setReturnValue(false);
    }
}