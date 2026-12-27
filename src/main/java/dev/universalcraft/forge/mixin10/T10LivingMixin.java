package dev.universalcraft.forge.mixin10;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.T10Living;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Forge 1.20.1's combat and living events where its LivingEntity patch posts them: LivingAttackEvent (hurtServer, not
 * players: T10PlayerMixin), LivingHurtEvent and LivingDamageEvent (actuallyHurt), LivingDeathEvent (die),
 * LivingDropsEvent (dropAllDeathLoot, with the drops captured), LivingExperienceDropEvent (dropExperience),
 * MobEffectEvent (Applicable, Added, Expired, Remove), LivingEquipmentChangeEvent and
 * LivingEntityUseItemEvent (Start, Tick, Stop, Finish).
 */
@Mixin(LivingEntity.class)
abstract class T10LivingMixin {
    @Shadow protected int lastHurtByPlayerMemoryTime;
    @Shadow protected int useItemRemaining;
    @Shadow @Final private Map<Holder<MobEffect>, MobEffectInstance> activeEffects;

    @Shadow protected abstract void onEffectsRemoved(Collection<MobEffectInstance> effects);
    @Shadow protected abstract void completeUsingItem();

    @Unique private float universalcraft$hurt = Float.NaN;
    @Unique private int universalcraft$useDuration = -1;

    @Unique
    private LivingEntity universalcraft$self() {
        return (LivingEntity) (Object) this;
    }

    // ---- LivingAttackEvent: ForgeHooks.onLivingAttack at the start of hurt (players post it in Player.hurtServer)

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void universalcraft$attack(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof Player) && !T10Living.onLivingAttack(universalcraft$self(), source, amount)) cir.setReturnValue(false);
    }

    // ---- LivingHurtEvent before armor; LivingDamageEvent after absorption (the absorbed-damage stat stays as before)

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void universalcraft$hurt(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
        universalcraft$hurt = Float.NaN;
        if (universalcraft$self().isInvulnerableTo(level, source)) return;
        float hurt = T10Living.onLivingHurt(universalcraft$self(), source, amount);
        if (hurt <= 0) {
            ci.cancel();
            return;
        }
        universalcraft$hurt = hurt;
    }

    @ModifyArg(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"), index = 1)
    private float universalcraft$hurtAmount(float amount) {
        float hurt = universalcraft$hurt;
        universalcraft$hurt = Float.NaN;
        return Float.isNaN(hurt) ? amount : hurt;
    }

    /** The damage left after absorption is in the amount's slot; its 6th load is the "!= 0" test before it is taken. */
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "LOAD", ordinal = 5), index = 3, argsOnly = true)
    private float universalcraft$damage(float damage, ServerLevel level, DamageSource source, float amount) {
        return T10Living.onLivingDamage(universalcraft$self(), source, damage);
    }

    // ---- LivingDeathEvent: cancelling stops the death

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void universalcraft$death(DamageSource source, CallbackInfo ci) {
        if (T10Living.onLivingDeath(universalcraft$self(), source)) ci.cancel();
    }

    // ---- LivingDropsEvent: the death drops are captured, then added unless the event is cancelled

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void universalcraft$captureDrops(ServerLevel level, DamageSource source, CallbackInfo ci) {
        ((T10Living.Drops) this).universalcraft$captureDrops(new ArrayList<>());
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
    private void universalcraft$drops(ServerLevel level, DamageSource source, CallbackInfo ci) {
        Collection<ItemEntity> drops = ((T10Living.Drops) this).universalcraft$captureDrops(null);
        if (drops == null) return;
        int looting = ForgeHooks.getLootingLevel(universalcraft$self(), source.getEntity(), source);
        if (!T10Living.onLivingDrops(universalcraft$self(), source, drops, looting, lastHurtByPlayerMemoryTime > 0)) {
            for (ItemEntity drop : drops) level.addFreshEntity(drop);
        }
    }

    /** A living entity's own drop (a player's inventory on death) goes to the capture too, as in Forge's ServerPlayer.drop. */
    @Redirect(method = "drop", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean universalcraft$captureDrop(Level level, Entity entity) {
        Collection<ItemEntity> captured = ((T10Living.Drops) this).universalcraft$captureDrops();
        if (captured != null && entity instanceof ItemEntity item) {
            captured.add(item);
            return true;
        }
        return level.addFreshEntity(entity);
    }

    // ---- LivingExperienceDropEvent

    @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)I"))
    private int universalcraft$experience(LivingEntity self, ServerLevel level, Entity killer, Operation<Integer> original) {
        int reward = original.call(self, level, killer);
        return T10Living.getExperienceDrop(self, self.getLastHurtByPlayer(), reward);
    }

    // ---- MobEffectEvent

    @WrapOperation(method = "tickEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;tickServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/lang/Runnable;)Z"))
    private boolean universalcraft$expired(MobEffectInstance effect, ServerLevel level, LivingEntity entity, Runnable onUpdate, Operation<Boolean> original) {
        boolean active = original.call(effect, level, entity, onUpdate);
        if (!active) MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Expired(universalcraft$self(), effect));
        return active;
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void universalcraft$applicable(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        MobEffectEvent.Applicable event = new MobEffectEvent.Applicable(universalcraft$self(), effect);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.getResult() != Event.Result.DEFAULT) cir.setReturnValue(event.getResult() == Event.Result.ALLOW);
    }

    @WrapOperation(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object universalcraft$added(Map<?, ?> map, Object key, Operation<Object> original,
                                        @Local(argsOnly = true) MobEffectInstance effect, @Local(argsOnly = true) Entity source) {
        Object old = original.call(map, key);
        MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Added(universalcraft$self(), (MobEffectInstance) old, effect, source));
        return old;
    }

    @Inject(method = "removeEffect", at = @At("HEAD"), cancellable = true)
    private void universalcraft$remove(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(universalcraft$self(), effect.value()))) cir.setReturnValue(false);
    }

    /** Each effect may be kept by cancelling its Remove event; if none is kept the game clears them all as usual. */
    @Inject(method = "removeAllEffects", at = @At("HEAD"), cancellable = true)
    private void universalcraft$removeAll(CallbackInfoReturnable<Boolean> cir) {
        if (universalcraft$self().level().isClientSide() || activeEffects.isEmpty()) return;
        List<MobEffectInstance> removed = new ArrayList<>();
        boolean kept = false;
        for (MobEffectInstance effect : new ArrayList<>(activeEffects.values())) {
            if (MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Remove(universalcraft$self(), effect))) kept = true;
            else removed.add(effect);
        }
        if (!kept) return;
        for (MobEffectInstance effect : removed) activeEffects.remove(effect.getEffect());
        if (!removed.isEmpty()) onEffectsRemoved(removed);
        cir.setReturnValue(true);
    }

    // ---- LivingEquipmentChangeEvent

    @WrapOperation(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;equipmentHasChanged(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean universalcraft$equipment(LivingEntity self, ItemStack from, ItemStack to, Operation<Boolean> original, @Local EquipmentSlot slot) {
        boolean changed = original.call(self, from, to);
        if (changed) MinecraftForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(self, slot, from, to));
        return changed;
    }

    // ---- LivingEntityUseItemEvent

    /** Start: the duration listeners settle on is the use time; cancelled or under 1 (Forge's default config), no use. */
    @Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$useStart(net.minecraft.world.InteractionHand hand, CallbackInfo ci) {
        universalcraft$useDuration = -1;
        LivingEntity self = universalcraft$self();
        ItemStack stack = self.getItemInHand(hand);
        if (stack.isEmpty() || self.isUsingItem()) return;
        int duration = T10Living.onItemUseStart(self, stack, stack.getUseDuration(self));
        if (duration < 1) {
            ci.cancel();
            return;
        }
        universalcraft$useDuration = duration;
    }

    @WrapOperation(method = "startUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getUseDuration(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int universalcraft$useDuration(ItemStack stack, LivingEntity entity, Operation<Integer> original) {
        int duration = universalcraft$useDuration;
        universalcraft$useDuration = -1;
        return duration >= 0 ? duration : original.call(stack, entity);
    }

    /**
     * Tick: the time left listeners settle on replaces it; cancelled gives -1. At 0 or less Forge skips the item's tick
     * and finishes the use (its "<= 0" test); above that the game's own update does the same as Forge's.
     */
    @Inject(method = "updateUsingItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$useTick(ItemStack stack, CallbackInfo ci) {
        LivingEntity self = universalcraft$self();
        if (!stack.isEmpty()) useItemRemaining = T10Living.onItemUseTick(self, stack, useItemRemaining);
        if (useItemRemaining > 0) return;
        ci.cancel();
        if (--useItemRemaining <= 0 && !self.level().isClientSide() && !stack.useOnRelease()) completeUsingItem();
    }

    /** Stop: cancelling skips the item's releaseUsing. */
    @WrapOperation(method = "releaseUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;releaseUsing(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V"))
    private void universalcraft$useStop(ItemStack stack, Level level, LivingEntity entity, int remaining, Operation<Void> original) {
        if (!T10Living.onUseItemStop(entity, stack, remaining)) original.call(stack, level, entity, remaining);
    }

    /** Finish: the event has a copy of the stack from before; the result listeners settle on goes to the hand. */
    @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack universalcraft$useFinish(ItemStack stack, Level level, LivingEntity entity, Operation<ItemStack> original) {
        ItemStack copy = stack.copy();
        ItemStack result = original.call(stack, level, entity);
        return T10Living.onItemUseFinish(entity, copy, useItemRemaining, result);
    }
}