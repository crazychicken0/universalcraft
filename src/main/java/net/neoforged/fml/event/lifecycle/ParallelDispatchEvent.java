package net.neoforged.fml.event.lifecycle;

import dev.universalcraft.neo.NeoMods;
import net.neoforged.fml.ModContainer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Setup runs on one thread here; enqueued work runs once every mod has had the event, as in NeoForge. */
public abstract class ParallelDispatchEvent extends ModLifecycleEvent {
    protected ParallelDispatchEvent(ModContainer container) {
        super(container);
    }

    public CompletableFuture<Void> enqueueWork(Runnable work) {
        return enqueueWork(() -> {
            work.run();
            return null;
        });
    }

    public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
        CompletableFuture<T> out = new CompletableFuture<>();
        NeoMods.later(getContainer(), () -> out.complete(work.get()));
        return out;
    }
}
