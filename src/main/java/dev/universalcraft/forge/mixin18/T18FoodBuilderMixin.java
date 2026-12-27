package dev.universalcraft.forge.mixin18;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.T18FoodData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Mixin(FoodProperties.Builder.class)
public abstract class T18FoodBuilderMixin implements T18FoodData {
    @Unique private final List<Pair<Supplier<MobEffectInstance>, Float>> universalcraft$effects = new ArrayList<>();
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
        universalcraft$effects.addAll(effects);
    }

    @Override
    public void universalcraft$fast(boolean fast) {
        universalcraft$fast = fast;
    }

    @Inject(method = "build", at = @At("RETURN"))
    private void universalcraft$keep(CallbackInfoReturnable<FoodProperties> info) {
        T18FoodData built = (T18FoodData) (Object) info.getReturnValue();
        built.universalcraft$effects(List.copyOf(universalcraft$effects));
        built.universalcraft$fast(universalcraft$fast);
    }
}
