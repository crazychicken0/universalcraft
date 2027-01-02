package dev.universalcraft.shim;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** PreparableReloadListener of before 1.21.2 (rule "implement"): mods' readers and lambdas keep their old reload. */
public interface NeoReloadListener extends PreparableReloadListener {
    CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepareProfiler,
                                   ProfilerFiller applyProfiler, Executor prepare, Executor apply);

    @Override
    default CompletableFuture<Void> reload(SharedState state, Executor prepare, PreparationBarrier barrier, Executor apply) {
        return reload(barrier, state.resourceManager(), InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, prepare, apply);
    }
}
