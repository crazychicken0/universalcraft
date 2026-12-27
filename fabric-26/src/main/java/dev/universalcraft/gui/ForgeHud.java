package dev.universalcraft.gui;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Puts Forge's HUD overlays (ForgeOverlays) on Fabric API's HUD elements, for 26.4, where an element records into the
 * extractor and is not given the DeltaTracker (it is the game's).
 */
public final class ForgeHud {
    private ForgeHud() {}

    private static final Identifier START = Identifier.fromNamespaceAndPath("universalcraft", "forge_hud_start");

    static float partialTick() { return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); }

    static Identifier element(String field) {
        if ("STATUS_EFFECTS".equals(field)) field = "MOB_EFFECTS";
        try {
            return (Identifier) VanillaHudElements.class.getField(field).get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static void install() {
        HudElementRegistry.addFirst(START, g -> ForgeOverlays.startFrame());
        for (String field : ForgeOverlays.elements()) {
            Identifier id = element(field);
            if (id == null) continue;
            HudElementRegistry.replaceElement(id, vanilla -> new HudElement() {
                @Override
                public void update(net.minecraft.client.DeltaTracker delta) { vanilla.update(delta); }

                @Override
                public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g) {
                    ForgeOverlays.vanilla(field, g, partialTick(), () -> vanilla.extractRenderState(g));
                }
            });
        }
        for (ForgeOverlays.Registered r : ForgeOverlays.registered()) {
            HudElement element = g -> ForgeOverlays.custom(r.overlay(), g, partialTick());
            Identifier id = r.overlay().id();
            Identifier anchor = r.anchor() == null ? null : anchorOf(r.anchor());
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

    private static Identifier anchorOf(Identifier forgeId) {
        String field = ForgeOverlays.elementOf(forgeId);
        if (field != null) return element(field);
        return ForgeOverlays.isVanilla(forgeId) ? null : forgeId;
    }
}
