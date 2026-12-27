package dev.universalcraft.shim;

import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;

/** ItemPropertyFunction of before 1.21.4 (adapt rule in screens33-26.rules): it was given the entity, not an ItemOwner. */
public final class S33ItemProperty {
    private S33ItemProperty() {
    }

    public static LivingEntity living(ItemOwner owner) {
        return owner == null ? null : owner.asLivingEntity();
    }
}