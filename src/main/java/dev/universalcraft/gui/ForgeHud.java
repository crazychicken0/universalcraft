package dev.universalcraft.gui;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.ResourceLocation;

/**
 * Puts Forge's HUD overlays (ForgeOverlays) on Fabric API's HUD elements, for 1.21.10. fabric-26 has its own copy,
 * because the element interface changed there.
 */
public final class ForgeHud {
    private ForgeHud() {}

    private static final ResourceLocation START = ResourceLocation.fromNamespaceAndPath("universalcraft", "forge_hud_start");

    static float partialTick(DeltaTracker delta) { return delta.getGameTimeDeltaPartialTick(false); }

    /** The id of a VanillaHudElements field, or null if this Fabric API has no such element. */
    static ResourceLocation element(String field) {
        if ("STATUS_EFFECTS".equals(field)) field = statusEffects();
        try {
            return (ResourceLocation) VanillaHudElements.class.getField(field).get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static String statusEffects() {
        try {
            VanillaHudElements.class.getField("STATUS_EFFECTS");
            return "STATUS_EFFECTS";
        } catch (NoSuchFieldException e) {
            return "MOB_EFFECTS";
        }
    }

    public static void install() {
        HudElementRegistry.addFirst(START, (g, delta) -> ForgeOverlays.startFrame());
        for (String field : ForgeOverlays.elements()) {
            ResourceLocation id = element(field);
            if (id == null) continue;
            HudElementRegistry.replaceElement(id, vanilla -> (HudElement) (g, delta) ->
                    ForgeOverlays.vanilla(field, g, partialTick(delta), () -> vanilla.render(g, delta)));
        }
        for (ForgeOverlays.Registered r : ForgeOverlays.registered()) {
            HudElement element = (g, delta) -> ForgeOverlays.custom(r.overlay(), g, partialTick(delta));
            ResourceLocation id = r.overlay().id();
            ResourceLocation anchor = r.anchor() == null ? null : anchorOf(r.anchor());
            if (anchor == null) {
                if (r.above()) HudElementRegistry.addLast(id, element);
                else HudElementRegistry.attachElementAfter(START, id, element);
            } else if (r.above()) {
                HudElementRegistry.attachElementAfter(anchor, id, element);
            } else {
                HudElementRegistry.attachElementBefore(anchor, id, element);
            }
        }
    }

    /** A Forge overlay id as the Fabric element to attach to: a game part's element, or a registered overlay itself. */
    private static ResourceLocation anchorOf(ResourceLocation forgeId) {
        String field = ForgeOverlays.elementOf(forgeId);
        if (field != null) return element(field);
        // DEBUG_TEXT and FPS_GRAPH have no element: their neighbours are placed as if against all others
        return ForgeOverlays.isVanilla(forgeId) ? null : forgeId;
    }
}
