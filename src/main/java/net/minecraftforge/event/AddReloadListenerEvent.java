package net.minecraftforge.event;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.eventbus.api.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's event for adding server data reload listeners. As in Forge it is posted on the Forge bus each time the
 * server's data is loaded (at start and on /reload), from ReloadableServerResources.loadResources, and the listeners
 * added run after the game's own, in the order added (UniversalCraft's ForgeReloadMixin).
 *
 * <p>Forge wrapped each listener so that it did nothing once mod loading had failed; Fabric has no such state, so
 * listeners are kept as given. The condition context sees the tags being loaded with this data, as Forge's did, but
 * cannot list all tags of a registry (see ForgeConditions).
 */
public class AddReloadListenerEvent extends Event {
    private final List<PreparableReloadListener> listeners = new ArrayList<>();
    private final ReloadableServerResources serverResources;
    private final RegistryAccess registryAccess;
    private final ICondition.IContext conditionContext;

    public AddReloadListenerEvent(ReloadableServerResources serverResources, RegistryAccess registryAccess, ICondition.IContext conditionContext) {
        this.serverResources = serverResources;
        this.registryAccess = registryAccess;
        this.conditionContext = conditionContext;
    }

    public void addListener(PreparableReloadListener listener) {
        listeners.add(listener);
    }

    public List<PreparableReloadListener> getListeners() {
        return ImmutableList.copyOf(listeners);
    }

    public ReloadableServerResources getServerResources() {
        return serverResources;
    }

    public ICondition.IContext getConditionContext() {
        return conditionContext;
    }

    public RegistryAccess getRegistryAccess() {
        return registryAccess;
    }
}
