package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Pre-1.21.4 item predicates. Lambdas implement unclampedCall, but a class can override call itself. */
@FunctionalInterface
public interface C27ClampedItemProperty extends RangeSelectItemModelProperty {
    float unclampedCall(ItemStack stack, ClientLevel level, LivingEntity entity, int seed);

    default float call(ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
        return Math.clamp(unclampedCall(stack, level, entity, seed), 0.0F, 1.0F);
    }

    @Override
    default float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        return call(stack, level, S33ItemProperty.living(owner), seed);
    }

    @Override
    default MapCodec<? extends RangeSelectItemModelProperty> type() {
        return MapCodec.unit(this);
    }
}
