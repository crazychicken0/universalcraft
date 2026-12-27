package dev.universalcraft.forge.mixin18;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.T18FoodData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

/** tinkers18: an old mod's food gives its effects when eaten, as 1.20.1's LivingEntity.addEatEffect did. */
@Mixin(FoodProperties.class)
public abstract class T18FoodMixin implements T18FoodData {
    @Unique private List<Pair<Supplier<MobEffectInstance>, Float>> universalcraft$effects = List.of();
    @Unique private boolean universalcraft$fast;

    @Override
    public List<Pair<Supplier<MobEffectInstance>, Float>> universalcraft$effects() {
        return universalcraft$effects;
    }

    @Override
    public boolean universalcraft$fast() {
        return universalcraft$fast;
    }

    @Override
    public void universalcraft$effects(List<Pair<Supplier<MobEffectInstance>, Float>> effects) {
        universalcraft$effects = effects;
    }

    @Override
    public void universalcraft$fast(boolean fast) {
        universalcraft$fast = fast;
    }

    @Inject(method = "onConsume", at = @At("TAIL"))
    private void universalcraft$eatEffects(Level level, LivingEntity eater, ItemStack stack, Consumable consumable,
                                           CallbackInfo info) {
        if (level.isClientSide()) {
            return;
        }
        for (Pair<Supplier<MobEffectInstance>, Float> effect : universalcraft$effects) {
            MobEffectInstance instance = effect.getFirst().get();
            if (instance != null && level.getRandom().nextFloat() < effect.getSecond()) {
                eater.addEffect(new MobEffectInstance(instance));
            }
        }
    }
}
