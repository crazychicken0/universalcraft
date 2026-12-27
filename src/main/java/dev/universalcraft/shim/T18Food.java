package dev.universalcraft.shim;

import com.mojang.datafixers.util.Pair;
import dev.universalcraft.forge.T18FoodData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** tinkers18: 1.20.1's food effects and fast food (tinkers18.rules). */
public final class T18Food {
    private T18Food() {
    }

    public static FoodProperties.Builder effect(FoodProperties.Builder builder, Supplier<MobEffectInstance> effect,
                                                float chance) {
        ((T18FoodData) (Object) builder).universalcraft$effects(List.of(Pair.of(effect, chance)));
        return builder;
    }

    public static FoodProperties.Builder effectNow(FoodProperties.Builder builder, MobEffectInstance effect,
                                                   float chance) {
        return effect(builder, () -> effect, chance);
    }

    public static FoodProperties.Builder fast(FoodProperties.Builder builder) {
        ((T18FoodData) (Object) builder).universalcraft$fast(true);
        return builder;
    }

    /** 1.20.1 getEffects(): a copy of each effect with its chance. The game's own foods keep theirs elsewhere. */
    public static List<Pair<MobEffectInstance, Float>> effects(FoodProperties food) {
        return ((T18FoodData) (Object) food).universalcraft$effects().stream()
                .map(pair -> Pair.of(pair.getFirst().get(), pair.getSecond()))
                .toList();
    }

    /** Forge's Item.getFoodProperties(stack, eater). */
    public static FoodProperties ofStack(Item item, ItemStack stack, LivingEntity eater) {
        return stack.get(DataComponents.FOOD);
    }

    /** 1.20.1's field Item.foodProperties. */
    public static FoodProperties ofItem(Item item) {
        return item.components().get(DataComponents.FOOD);
    }
}
