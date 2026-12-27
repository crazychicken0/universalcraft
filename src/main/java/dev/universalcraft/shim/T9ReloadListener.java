package dev.universalcraft.shim;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * What a mod's class or interface that lists PreparableReloadListener lists instead, for mods made before 1.21.2
 * ("implement" rule, tinkers9). Their reload(barrier, manager, profiler, profiler, background, game) is declared here
 * under its intermediary name; the game's reload(state, background, barrier, game) calls it with the state's resource
 * manager. The profilers are inactive ones: the game no longer hands reload listeners a profiler. 26.4 has a copy.
 */
public interface T9ReloadListener extends PreparableReloadListener {
    CompletableFuture<Void> method_25931(PreparableReloadListener.PreparationBarrier barrier, ResourceManager manager,
                                         ProfilerFiller preparation, ProfilerFiller reload, Executor background, Executor game);

    @Override
    default CompletableFuture<Void> reload(PreparableReloadListener.SharedState state, Executor background,
                                           PreparableReloadListener.PreparationBarrier barrier, Executor game) {
        return method_25931(barrier, state.resourceManager(), InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, background, game);
    }
}