package dev.universalcraft.forge.mixin4;

import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * Forge's ItemStack, which asks the item for its damage, maximum damage, whether it can be damaged, and how much
 * damage to take, where Forge did. Only items whose class overrides a hook are asked, so others keep the game's answer.
 * The stack size is in ForgeStackSizeMixin, which 26.4 needs its own copy of.
 */
@Mixin(ItemStack.class)
abstract class ForgeItemHookStackMixin implements ForgeItemHooks.StackAccess {
    private ItemStack universalcraft$self() {
        return (ItemStack) (Object) this;
    }

    @Inject(method = "getMaxDamage", at = @At("HEAD"), cancellable = true)
    private void universalcraft$maxDamage(CallbackInfoReturnable<Integer> cir) {
        Item item = universalcraft$self().getItem();
        if (ForgeItemHooks.overrides(item, "getMaxDamage", ItemStack.class)) cir.setReturnValue(ForgeItemHooks.item(item).getMaxDamage(universalcraft$self()));
    }

    @Inject(method = "getDamageValue", at = @At("HEAD"), cancellable = true)
    private void universalcraft$damage(CallbackInfoReturnable<Integer> cir) {
        Item item = universalcraft$self().getItem();
        if (ForgeItemHooks.overrides(item, "getDamage", ItemStack.class)) cir.setReturnValue(ForgeItemHooks.item(item).getDamage(universalcraft$self()));
    }

    @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
    private void universalcraft$setDamage(int damage, CallbackInfo ci) {
        Item item = universalcraft$self().getItem();
        if (ForgeItemHooks.overrides(item, "setDamage", ItemStack.class, int.class)) {
            ForgeItemHooks.item(item).setDamage(universalcraft$self(), damage);
            ci.cancel();
        }
    }

    /** Forge: {@code !isEmpty() && item.isDamageable(this) && !unbreakable}. */
    @Inject(method = "isDamageableItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$damageable(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = universalcraft$self();
        Item item = self.getItem();
        if (ForgeItemHooks.overrides(item, "isDamageable", ItemStack.class) || ForgeItemHooks.overrides(item, "canBeDepleted")) {
            cir.setReturnValue(!self.isEmpty() && ForgeItemHooks.item(item).isDamageable(self) && !self.has(DataComponents.UNBREAKABLE));
        }
    }

    /** Forge asks damageItem before the stack takes damage from a holder. */
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), argsOnly = true)
    private int universalcraft$damageItem(int amount, @Local(argsOnly = true) LivingEntity holder, @Local(argsOnly = true) EquipmentSlot slot) {
        Consumer<LivingEntity> onBroken = e -> dev.universalcraft.forge.ForgeBreak.broken(e, universalcraft$self(), slot);
        return ForgeItemHooks.damageItem(universalcraft$self(), amount, holder, onBroken);
    }

    @Override
    public void onStopUsing(LivingEntity entity, int count) {
        ItemStack self = universalcraft$self();
        ForgeItemHooks.item(self.getItem()).onStopUsing(self, entity, count);
    }

    @Override
    public boolean onBlockStartBreak(BlockPos pos, Player player) {
        ItemStack self = universalcraft$self();
        return !self.isEmpty() && ForgeItemHooks.item(self.getItem()).onBlockStartBreak(self, pos, player);
    }

    @Override
    public boolean isNotReplaceableByPickAction(Player player, int inventorySlot) {
        ItemStack self = universalcraft$self();
        return ForgeItemHooks.item(self.getItem()).isNotReplaceableByPickAction(self, player, inventorySlot);
    }
}
