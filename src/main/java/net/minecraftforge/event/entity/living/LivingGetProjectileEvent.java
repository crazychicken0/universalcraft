package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Which ammunition a weapon uses, asked by ForgeHooks.getProjectile (T7ProjectileMixin, at LivingEntity.getProjectile). */
public class LivingGetProjectileEvent extends LivingEvent {
    private final ItemStack projectileWeaponItemStack;
    private ItemStack projectileItemStack;

    public LivingGetProjectileEvent(LivingEntity entity, ItemStack weapon, ItemStack ammo) {
        super(entity);
        this.projectileWeaponItemStack = weapon;
        this.projectileItemStack = ammo;
    }

    public ItemStack getProjectileWeaponItemStack() {
        return projectileWeaponItemStack;
    }

    public ItemStack getProjectileItemStack() {
        return projectileItemStack;
    }

    public void setProjectileItemStack(ItemStack stack) {
        this.projectileItemStack = stack;
    }
}