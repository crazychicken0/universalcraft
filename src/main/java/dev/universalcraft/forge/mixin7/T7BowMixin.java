package dev.universalcraft.forge.mixin7;

import dev.universalcraft.shim.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's ArrowNockEvent as a bow starts being drawn (an action set by a listener is the result) and ArrowLooseEvent
 * as a player lets go of it (cancelling fires nothing; the charge a listener sets is the one shot with).
 */
@Mixin(BowItem.class)
abstract class T7BowMixin {
    @Unique private static final ThreadLocal<int[]> universalcraft$charge = new ThreadLocal<>();

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void universalcraft$nock(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        boolean hasAmmo = !player.getProjectile(stack).isEmpty();
        InteractionResultHolder<ItemStack> action = ForgeEventFactory.onArrowNock(stack, level, player, hand, hasAmmo);
        if (action != null) cir.setReturnValue(action.method_5467());
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void universalcraft$loose(ItemStack stack, Level level, LivingEntity entity, int timeLeft, CallbackInfoReturnable<Boolean> cir) {
        universalcraft$charge.remove();
        if (!(entity instanceof Player player)) return;
        int charge = ((BowItem) (Object) this).getUseDuration(stack, entity) - timeLeft;
        boolean hasAmmo = !player.getProjectile(stack).isEmpty() || player.hasInfiniteMaterials();
        int now = ForgeEventFactory.onArrowLoose(stack, level, player, charge, hasAmmo);
        if (now < 0) {
            cir.setReturnValue(false);
            return;
        }
        if (now != charge) universalcraft$charge.set(new int[] {now});
    }

    @ModifyArg(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
    private int universalcraft$looseCharge(int charge) {
        int[] set = universalcraft$charge.get();
        universalcraft$charge.remove();
        return set == null ? charge : set[0];
    }
}