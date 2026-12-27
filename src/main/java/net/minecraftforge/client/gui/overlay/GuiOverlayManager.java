package net.minecraftforge.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Forge's overlays by id: the game's parts and what mods registered. */
public final class GuiOverlayManager {
    private GuiOverlayManager() {
    }

    public static NamedGuiOverlay findOverlay(ResourceLocation id) {
        for (NamedGuiOverlay overlay : getOverlays()) if (overlay.id().equals(id)) return overlay;
        return null;
    }

    public static List<NamedGuiOverlay> getOverlays() {
        List<NamedGuiOverlay> all = new ArrayList<>();
        for (VanillaGuiOverlay o : VanillaGuiOverlay.values()) all.add(o.type());
        for (dev.universalcraft.gui.ForgeOverlays.Registered r : dev.universalcraft.gui.ForgeOverlays.registered()) all.add(r.overlay());
        return all;
    }
}