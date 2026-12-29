package dev.universalcraft.neo;

import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * NeoForge works out block states' caches once everything is registered; the game here does it as each block is
 * registered. A mod's shape may ask for a block that comes later, so while NeoForge mods register, the states wait.
 */
public final class NeoStateCaches {
    private static Set<BlockBehaviour.BlockStateBase> held;
    private static Thread holder;

    private NeoStateCaches() {
    }

    static synchronized void begin() {
        held = new LinkedHashSet<>();
        holder = Thread.currentThread();
    }

    public static synchronized boolean hold(BlockBehaviour.BlockStateBase state) {
        if (held == null || Thread.currentThread() != holder) return false;
        held.add(state);
        return true;
    }

    static void end() {
        Set<BlockBehaviour.BlockStateBase> states;
        synchronized (NeoStateCaches.class) {
            states = held;
            held = null;
            holder = null;
        }
        if (states != null) states.forEach(BlockBehaviour.BlockStateBase::initCache);
    }
}
