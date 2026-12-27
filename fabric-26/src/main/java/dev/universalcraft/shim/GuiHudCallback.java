package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Fabric API's HudRenderCallback, which its 26.4 release dropped for HudElementRegistry (gui26.rules points mods at
 * this). Its listeners are run by one HUD element added after all others, where the callback used to run: after the
 * game's HUD. The element is added when a mod first uses the event.
 */
public interface GuiHudCallback {
    Event<GuiHudCallback> EVENT = Registration.event();

    void onHudRender(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);

    final class Registration {
        private Registration() {}

        static Event<GuiHudCallback> event() {
            Event<GuiHudCallback> event = EventFactory.createArrayBacked(GuiHudCallback.class, listeners -> (g, delta) -> {
                for (GuiHudCallback l : listeners) l.onHudRender(g, delta);
            });
            HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("universalcraft", "hud_render_callback"),
                    g -> event.invoker().onHudRender(g, Minecraft.getInstance().getDeltaTracker()));
            return event;
        }
    }
}
