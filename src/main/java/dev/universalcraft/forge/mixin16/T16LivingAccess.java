package dev.universalcraft.forge.mixin16;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** LivingEntity's copies of what each slot held when equipment changes were last collected (1.20.1's lastHandItemStacks). */
@Mixin(LivingEntity.class)
public interface T16LivingAccess {
    @Accessor("lastEquipmentItems")
    Map<EquipmentSlot, ItemStack> universalcraft$lastEquipmentItems();
}
