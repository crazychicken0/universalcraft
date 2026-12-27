package dev.universalcraft.forge.mixin16;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 26.4: LivingEntity's swing state, which replaced the swinging, swingTime and swingingArm fields (T16Swing). */
@Mixin(LivingEntity.class)
public interface T16SwingAccess {
    @Accessor("swingState")
    LivingEntity.SwingState universalcraft$swingState();

    @Invoker("getModifiedSwingDuration")
    int universalcraft$swingDuration(SwingAnimation animation);
}
