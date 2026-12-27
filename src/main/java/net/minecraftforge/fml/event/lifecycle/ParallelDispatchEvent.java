package net.minecraftforge.fml.event.lifecycle;

import dev.universalcraft.forge.ForgeMods;
import net.minecraftforge.fml.ModContainer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Forge runs these on several threads and queued work on the main one. Here both happen on the main thread. */
public class ParallelDispatchEvent extends ModLifecycleEvent {
    public ParallelDispatchEvent(ModContainer container) {
        super(container);
    }

    /** Runs once every mod has handled the event. */
    public CompletableFuture<Void> enqueueWork(Runnable work) {
        return logged(CompletableFuture.runAsync(work, ForgeMods::later));
    }

    public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
        return logged(CompletableFuture.supplyAsync(work, ForgeMods::later));
    }

    /** A failure of queued work stays in its future, where nobody may look: say it. */
    private <T> CompletableFuture<T> logged(CompletableFuture<T> future) {
        String mod = net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace();
        return future.whenComplete((value, e) -> {
            if (e != null) dev.universalcraft.forge.StartFailures.report(mod, "queued set-up work", e);
        });
    }
}
