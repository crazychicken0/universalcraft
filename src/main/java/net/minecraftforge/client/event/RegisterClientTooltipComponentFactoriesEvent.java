package net.minecraftforge.client.event;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Posted to each mod's bus before client setup. A mod names what draws each kind of tooltip part its items return;
 * without that the game throws on an unknown part when the tooltip is shown.
 */
public class RegisterClientTooltipComponentFactoriesEvent extends Event implements IModBusEvent {
    private final Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> factories = new LinkedHashMap<>();

    public RegisterClientTooltipComponentFactoriesEvent() {
    }

    @SuppressWarnings("unchecked")
    public <T extends TooltipComponent> void register(Class<T> type, Function<? super T, ? extends ClientTooltipComponent> factory) {
        factories.put(type, part -> factory.apply((T) part));
    }

    /** What was registered; the factory of exactly the part's class, as Forge chose it. */
    public Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> factories() {
        return factories;
    }
}