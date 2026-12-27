package dev.universalcraft.forge.mixin18;

import dev.universalcraft.forge.T18FoodData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** tinkers18: 1.20.1's fast food was eaten in 16 ticks instead of 32. */
@Mixin(Item.Properties.class)
public abstract class T18FoodItemMixin {
    @Inject(method = "food(Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/Item$Properties;",
            at = @At("RETURN"))
    private void universalcraft$fastFood(FoodProperties food, CallbackInfoReturnable<Item.Properties> info) {
        if (((T18FoodData) (Object) food).universalcraft$fast()) {
            info.getReturnValue().component(DataComponents.CONSUMABLE,
                    Consumables.defaultFood().consumeSeconds(0.8F).build());
        }
    }
}
