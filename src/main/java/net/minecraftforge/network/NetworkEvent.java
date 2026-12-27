package net.minecraftforge.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

import java.util.concurrent.CompletableFuture;

/** Only the handler context of Forge's network events is offered; channels post no events here. */
public class NetworkEvent extends Event {
    private NetworkEvent() { }

    /**
     * What a message handler is told. Messages arrive on the game thread (Fabric delivers them there), so work given
     * to {@link #enqueueWork} runs at once, where Forge would run it on that thread a moment later.
     */
    public static class Context {
        private final NetworkDirection direction;
        private final ServerPlayer sender;
        private boolean handled;

        public Context(NetworkDirection direction, ServerPlayer sender) {
            this.direction = direction;
            this.sender = sender;
        }

        public NetworkDirection getDirection() {
            return direction;
        }

        public void setPacketHandled(boolean handled) {
            this.handled = handled;
        }

        public boolean getPacketHandled() {
            return handled;
        }

        public CompletableFuture<Void> enqueueWork(Runnable work) {
            try {
                work.run();
                return CompletableFuture.completedFuture(null);
            } catch (Throwable t) {
                return CompletableFuture.failedFuture(t);
            }
        }

        /** The player who sent a message to the server; null for messages to the client. */
        public ServerPlayer getSender() {
            return sender;
        }
    }
}
