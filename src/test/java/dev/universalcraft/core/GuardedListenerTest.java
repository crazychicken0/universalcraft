package dev.universalcraft.core;

import dev.universalcraft.forge.S35GuardedListener;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One mod's failing resource listener must neither fail nor block the load of all others. */
class GuardedListenerTest {
    private final AtomicInteger arrivals = new AtomicInteger();

    private final PreparableReloadListener.PreparationBarrier barrier = new PreparableReloadListener.PreparationBarrier() {
        @Override
        public <T> CompletableFuture<T> wait(T prepared) {
            arrivals.incrementAndGet();
            return CompletableFuture.completedFuture(prepared);
        }
    };

    private void run(PreparableReloadListener listener) throws Exception {
        Executor direct = Runnable::run;
        S35GuardedListener.of(listener).reload(null, direct, barrier, direct).get(5, TimeUnit.SECONDS);
        assertEquals(1, arrivals.get(), "every listener reports in exactly once");
    }

    @Test
    void throwsAtOnce() throws Exception {
        run((state, prepare, wait, apply) -> { throw new NoSuchMethodError("gone"); });
    }

    @Test
    void failsWhileReading() throws Exception {
        run((state, prepare, wait, apply) -> CompletableFuture.<Void>supplyAsync(() -> { throw new IllegalStateException("bad file"); }, prepare)
                .thenCompose(wait::wait));
    }

    @Test
    void failsWhileApplying() throws Exception {
        run((state, prepare, wait, apply) -> wait.wait("read").thenAcceptAsync(x -> { throw new NoSuchMethodError("gone"); }, apply));
    }

    @Test
    void worksAsBefore() throws Exception {
        AtomicInteger applied = new AtomicInteger();
        PreparableReloadListener good = (state, prepare, wait, apply) -> wait.wait("read").thenAcceptAsync(x -> applied.incrementAndGet(), apply);
        run(good);
        assertEquals(1, applied.get());
        PreparableReloadListener guarded = S35GuardedListener.of(good);
        assertTrue(guarded != good);
        assertSame(guarded, S35GuardedListener.of(guarded));
    }
}
