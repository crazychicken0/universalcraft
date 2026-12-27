package dev.universalcraft.forge.mixin10;

import dev.universalcraft.forge.T10Living;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

/** 26.4: the equipment a player drops on death (EntityEquipment.dropAll) goes to the owner's captured drops too. */
@Mixin(EntityEquipment.class)
abstract class T10EquipmentDropMixin {
    @Redirect(method = "dropAll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean universalcraft$capture(Level level, Entity entity, LivingEntity owner) {
        Collection<ItemEntity> captured = ((T10Living.Drops) owner).universalcraft$captureDrops();
        if (captured != null && entity instanceof ItemEntity item) return captured.add(item) || true;
        return level.addFreshEntity(entity);
    }
}