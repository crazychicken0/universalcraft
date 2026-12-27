package net.minecraftforge.client.event;

import dev.universalcraft.gui.ForgeOverlays;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Posted to each mod's bus before client setup. Overlays are added to Fabric API's HUD (ForgeHud) with the mod's
 * namespace, above or below another overlay (a VanillaGuiOverlay id or one registered here) or all of them.
 */
public class RegisterGuiOverlaysEvent extends Event implements IModBusEvent {
    private final String namespace;

    public RegisterGuiOverlaysEvent(String namespace) {
        this.namespace = namespace;
    }

    private ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public void registerBelowAll(String id, IGuiOverlay overlay) {
        ForgeOverlays.register(id(id), overlay, null, false);
    }

    public void registerBelow(ResourceLocation other, String id, IGuiOverlay overlay) {
        ForgeOverlays.register(id(id), overlay, other, false);
    }

    public void registerAbove(ResourceLocation other, String id, IGuiOverlay overlay) {
        ForgeOverlays.register(id(id), overlay, other, true);
    }

    public void registerAboveAll(String id, IGuiOverlay overlay) {
        ForgeOverlays.register(id(id), overlay, null, true);
    }
}
