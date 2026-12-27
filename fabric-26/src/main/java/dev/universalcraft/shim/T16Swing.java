package dev.universalcraft.shim;

import dev.universalcraft.forge.mixin16.T16SwingAccess;
import dev.universalcraft.forge.mixin16.T16SwingStateAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * tinkers16 (26.4): LivingEntity's swinging, swingTime and swingingArm fields and getCurrentSwingDuration, which 26.1
 * folded into a SwingState (a current swing with its hand, animation and duration, and a tick count). Old mods start a
 * swing by hand the way 1.20.1's LivingEntity.swing did (Mantle's OffhandCooldownTracker.swingHand): swingTime = -1,
 * swinging = true, swingingArm = hand. Here that starts the state's swing for that hand with the held item's attack
 * animation, as the game's own swing does. The old count was raised before the frame was drawn from it, the new one
 * after, so old swingTime = ticks - 1 (a fresh swing reads -1, as the old field right after a start).
 */
public final class T16Swing {
    private T16Swing() { }

    private static T16SwingStateAccess state(LivingEntity e) {
        return (T16SwingStateAccess) ((T16SwingAccess) e).universalcraft$swingState();
    }

    private static void start(LivingEntity e, InteractionHand hand) {
        SwingAnimation animation = e.getItemInHand(hand).getAttackAnimation();
        state(e).universalcraft$start(hand, animation, ((T16SwingAccess) e).universalcraft$swingDuration(animation));
    }

    public static boolean swinging(LivingEntity e) {
        return e.isSwinging();
    }

    /** false ends the swing; true starts one (main hand, as the old field's hand is set next) if none is running. */
    public static void setSwinging(LivingEntity e, boolean swinging) {
        if (!swinging) state(e).universalcraft$setCurrentSwing(null);
        else if (!e.isSwinging()) start(e, InteractionHand.MAIN_HAND);
    }

    /** The old count of the running swing (ticks - 1); 0 when none runs, as the old field was reset then. */
    public static int swingTime(LivingEntity e) {
        return e.isSwinging() ? state(e).universalcraft$ticks() - 1 : 0;
    }

    public static void setSwingTime(LivingEntity e, int swingTime) {
        state(e).universalcraft$setTicks(swingTime + 1);
    }

    /** The running swing's hand; the main hand when none runs (the old field kept the last one). */
    public static InteractionHand swingingArm(LivingEntity e) {
        LivingEntity.SwingDescription swing = e.getCurrentSwing();
        return swing == null ? InteractionHand.MAIN_HAND : swing.hand();
    }

    /** Setting the hand of a running swing makes it that hand's swing, keeping how far it is (at least its start). */
    public static void setSwingingArm(LivingEntity e, InteractionHand hand) {
        if (!e.isSwinging() || hand == null) return;
        LivingEntity.SwingDescription swing = e.getCurrentSwing();
        if (swing.hand() == hand) return;
        int ticks = Math.max(0, state(e).universalcraft$ticks());
        start(e, hand);
        state(e).universalcraft$setTicks(ticks);
    }

    /** LivingEntity.getCurrentSwingDuration: the running swing's length, else the main-hand item's (with haste and fatigue). */
    public static int swingDuration(LivingEntity e) {
        LivingEntity.SwingDescription swing = e.getCurrentSwing();
        if (swing != null) return swing.durationTicks();
        return ((T16SwingAccess) e).universalcraft$swingDuration(e.getMainHandItem().getAttackAnimation());
    }
}
