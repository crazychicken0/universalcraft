package dev.universalcraft.forge.mixin16;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 26.4: the swing's ticks and description, and starting a swing as LivingEntity.swing does (T16Swing). */
@Mixin(LivingEntity.SwingState.class)
public interface T16SwingStateAccess {
    @Accessor("ticks")
    int universalcraft$ticks();

    @Accessor("ticks")
    void universalcraft$setTicks(int ticks);

    @Accessor("currentSwing")
    void universalcraft$setCurrentSwing(LivingEntity.SwingDescription swing);

    @Invoker("start")
    void universalcraft$start(InteractionHand hand, SwingAnimation animation, int duration);
}
