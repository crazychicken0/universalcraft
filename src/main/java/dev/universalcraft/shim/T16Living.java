package dev.universalcraft.shim;

import dev.universalcraft.forge.mixin16.T16LivingAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;

/** tinkers16: LivingEntity and EnchantmentHelper members of 1.20.1 that later versions lack (tinkers16.rules). */
public final class T16Living {
    private T16Living() { }

    /**
     * LivingEntity.getLastHandItem(slot) (Forge access transformer): the copy of what the slot held when equipment
     * changes were last collected, which the game keeps for every slot now (empty before the first collection).
     */
    public static ItemStack lastHandItem(LivingEntity entity, EquipmentSlot slot) {
        ItemStack last = ((T16LivingAccess) entity).universalcraft$lastEquipmentItems().get(slot);
        return last == null ? ItemStack.EMPTY : last;
    }

    /** The armor list LivingEntity.getArmorSlots gave (WorldEntities), which remembers whose armor it is. */
    public static final class Equipment extends ArrayList<ItemStack> {
        final LivingEntity owner;

        public Equipment(LivingEntity owner, int size) {
            super(size);
            this.owner = owner;
        }
    }

    /**
     * EnchantmentHelper.getDamageProtection(armor, source): the protection of the enchantments on that armor. The game
     * now computes it per entity (each enchantment in a slot it applies to, with the source's conditions), so the
     * armor must be an entity's getArmorSlots list; its entity is asked. The game counts on the server only; Forge's
     * hurt events, where old mods ask this, run there.
     */
    public static int damageProtection(Iterable<ItemStack> armor, DamageSource source) {
        if (!(armor instanceof Equipment equipment)) {
            throw new UnsupportedOperationException("getDamageProtection needs an entity's getArmorSlots(); the game computes protection per entity now");
        }
        if (!(equipment.owner.level() instanceof ServerLevel level)) return 0;
        return (int) EnchantmentHelper.getDamageProtection(level, equipment.owner, source);
    }
}
