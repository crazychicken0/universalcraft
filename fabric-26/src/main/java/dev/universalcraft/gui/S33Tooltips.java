package dev.universalcraft.gui;

import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** The copy for 26.4, where Fabric API's event is ClientTooltipComponentCallback. */
public final class S33Tooltips {
    private S33Tooltips() {
    }

    static void register() {
        Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> all = new HashMap<>();
        java.util.List<RegisterClientTooltipComponentFactoriesEvent> events = new java.util.ArrayList<>();
        ForgeMods.post(mod -> {
            RegisterClientTooltipComponentFactoriesEvent event = new RegisterClientTooltipComponentFactoriesEvent();
            events.add(event);
            return event;
        });
        events.forEach(event -> all.putAll(event.factories()));
        if (all.isEmpty() || !FabricLoader.getInstance().isModLoaded("fabric-rendering-v1")) return;
        ClientTooltipComponentCallback.EVENT.register(part -> {
            Function<TooltipComponent, ClientTooltipComponent> factory = all.get(part.getClass());
            return factory == null ? null : factory.apply(part);
        });
    }
}