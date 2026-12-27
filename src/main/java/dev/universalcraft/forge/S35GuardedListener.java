package dev.universalcraft.forge;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A converted mod's client resource listener. The game drops every resource pack when one listener fails, and a client
 * whose mods are always on then shows a black window. So a mod's failure is logged and only that listener is skipped:
 * what it would have loaded is missing, the game goes on.
 */
public final class S35GuardedListener implements PreparableReloadListener {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private final PreparableReloadListener listener;

    private S35GuardedListener(PreparableReloadListener listener) {
        this.listener = listener;
    }

    public static PreparableReloadListener of(PreparableReloadListener listener) {
        return listener == null || listener instanceof S35GuardedListener ? listener : new S35GuardedListener(listener);
    }

    @Override
    public CompletableFuture<Void> reload(SharedState state, Executor prepare, PreparationBarrier barrier, Executor apply) {
        // All listeners wait for each other between reading and applying. One that failed before it got there still has
        // to report in, or the load never ends.
        AtomicBoolean arrived = new AtomicBoolean();
        PreparationBarrier watched = new PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T prepared) {
                arrived.set(true);
                return barrier.wait(prepared);
            }
        };
        CompletableFuture<Void> running;
        try {
            running = listener.reload(state, prepare, watched, apply);
        } catch (RuntimeException | LinkageError e) {
            running = CompletableFuture.failedFuture(e);
        }
        return running.handle((done, failure) -> failure).thenCompose(failure -> {
            if (failure == null) return CompletableFuture.<Void>completedFuture(null);
            LOG.error("The resource listener {} of a mod failed and was skipped; what it loads is missing", getName(), failure);
            return arrived.get() ? CompletableFuture.<Void>completedFuture(null) : barrier.<Void>wait(null);
        });
    }

    @Override
    public void prepareSharedState(SharedState state) {
        try {
            listener.prepareSharedState(state);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("The resource listener {} of a mod could not prepare", getName(), e);
        }
    }

    @Override
    public String getName() {
        return listener.getName();
    }
}
