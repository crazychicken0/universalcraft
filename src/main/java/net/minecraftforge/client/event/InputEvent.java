package net.minecraftforge.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's input events, on MinecraftForge.EVENT_BUS. Only InteractionKeyMappingTriggered for the use key is offered
 * (posted by ForgeUseItemMixin); the key, mouse button and scroll events and the attack and pick-block forms are not
 * posted here, so they are left out and still show as missing.
 */
public abstract class InputEvent extends Event {
    protected InputEvent() {
    }

    @Cancelable
    public static class InteractionKeyMappingTriggered extends InputEvent {
        private final int button;
        private final KeyMapping keyMapping;
        private final InteractionHand hand;
        private boolean handSwing = true;

        public InteractionKeyMappingTriggered(int button, KeyMapping keyMapping, InteractionHand hand) {
            this.button = button;
            this.keyMapping = keyMapping;
            this.hand = hand;
        }

        public int getButton() { return button; }

        public KeyMapping getKeyMapping() { return keyMapping; }

        public InteractionHand getHand() { return hand; }

        public boolean isAttack() { return button == 0; }

        public boolean isUseItem() { return button == 1; }

        public boolean isPickBlock() { return button == 2; }

        public void setSwingHand(boolean value) { handSwing = value; }

        public boolean shouldSwingHand() { return handSwing; }
    }
}
