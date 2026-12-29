package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.material.Fluid;

import java.lang.reflect.Field;
import java.util.function.Supplier;

/**
 * Forge's MobBucketItem takes suppliers. The mob is often registered after the item, so the item is made with another
 * and given its own once every registry has had its turn.
 */
public class OldMobBucketItem extends MobBucketItem {
    public OldMobBucketItem(Supplier<? extends EntityType<? extends Mob>> type, Supplier<? extends Fluid> fluid,
                            Supplier<? extends SoundEvent> sound, Item.Properties properties) {
        super(EntityTypes.COD, fluid.get(), sound.get(), properties);
        ForgeRegistration.onComplete(() -> give(type.get()));
    }

    public OldMobBucketItem(EntityType<? extends Mob> type, Fluid fluid, SoundEvent sound, Item.Properties properties) {
        super(type, fluid, sound, properties);
    }

    private void give(EntityType<?> type) {
        try {
            for (Field field : MobBucketItem.class.getDeclaredFields()) {
                if (field.getType() == EntityType.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    field.set(this, type);
                    return;
                }
            }
            throw new IllegalStateException("MobBucketItem has no mob field");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not give a bucket its mob", e);
        }
    }
}