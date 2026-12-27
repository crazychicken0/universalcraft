package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;

/** Forge's item use events, posted by tinkers10's T10LivingMixin where Forge's LivingEntity patch posts them. */
public class LivingEntityUseItemEvent extends LivingEvent {
    private final ItemStack item;
    private int duration;

    private LivingEntityUseItemEvent(LivingEntity entity, ItemStack item, int duration) {
        super(entity);
        this.item = item;
        this.setDuration(duration);
    }

    public ItemStack getItem() { return item; }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    /** Before use starts; the duration set is the use time; cancelling (or a duration under 1) starts nothing. */
    @Cancelable
    public static class Start extends LivingEntityUseItemEvent {
        public Start(LivingEntity entity, ItemStack item, int duration) {
            super(entity, item, duration);
        }
    }

    /** Every tick of use; the duration set is the time left; cancelling ends the use as finished. */
    @Cancelable
    public static class Tick extends LivingEntityUseItemEvent {
        public Tick(LivingEntity entity, ItemStack item, int duration) {
            super(entity, item, duration);
        }
    }

    /** As the item is let go before the end; cancelling skips the item's releaseUsing. */
    @Cancelable
    public static class Stop extends LivingEntityUseItemEvent {
        public Stop(LivingEntity entity, ItemStack item, int duration) {
            super(entity, item, duration);
        }
    }

    /** After the item finished being used; the result stack set is the one put in the hand. The item is a copy from before. */
    public static class Finish extends LivingEntityUseItemEvent {
        private ItemStack result;

        public Finish(LivingEntity entity, ItemStack item, int duration, ItemStack result) {
            super(entity, item, duration);
            this.setResultStack(result);
        }

        public ItemStack getResultStack() { return result; }
        public void setResultStack(ItemStack result) { this.result = result; }
    }
}