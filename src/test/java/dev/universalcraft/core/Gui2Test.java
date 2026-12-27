package dev.universalcraft.core;

import dev.universalcraft.forge.ForgeEventBus;
import dev.universalcraft.gui.ForgeOverlays;
import dev.universalcraft.shim.GuiIcons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The second GUI wave: Forge's HUD overlays, the old icons sheet, key conflict contexts. */
class Gui2Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void iconsSheetCellsAreFound() {
        assertTrue(GuiIcons.isSheet(ResourceLocation.withDefaultNamespace("textures/gui/icons.png")));
        assertFalse(GuiIcons.isSheet(ResourceLocation.withDefaultNamespace("textures/gui/widgets.png")));
        // the crosshair, whole
        GuiIcons.Cell c = GuiIcons.find(0, 0, 15, 15);
        assertEquals("hud/crosshair", GuiIcons.sprite(c).getPath());
        // a full heart; then half of the experience bar's background, as the bar draws it filling up
        assertEquals("hud/heart/full", GuiIcons.sprite(GuiIcons.find(52, 0, 9, 9)).getPath());
        GuiIcons.Cell bar = GuiIcons.find(0, 64, 91, 5);
        assertEquals("hud/experience_bar_background", GuiIcons.sprite(bar).getPath());
        // a region across two cells, or none, is not a sprite
        assertNull(GuiIcons.find(10, 0, 15, 9));
        assertNull(GuiIcons.find(200, 200, 8, 8));
        // no two cells overlap
        List<GuiIcons.Cell> all = GuiIcons.cells();
        for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) {
            GuiIcons.Cell a = all.get(i), b = all.get(j);
            boolean overlap = a.u() < b.u() + b.w() && b.u() < a.u() + a.w() && a.v() < b.v() + b.h() && b.v() < a.v() + a.h();
            assertFalse(overlap, a + " overlaps " + b);
        }
    }

    @Test
    void vanillaOverlaysNameTheGamesElements() {
        assertEquals("HEALTH_BAR", ForgeOverlays.elementOf(VanillaGuiOverlay.PLAYER_HEALTH.id()));
        assertEquals("minecraft:player_health", VanillaGuiOverlay.PLAYER_HEALTH.id().toString());
        assertTrue(ForgeOverlays.isVanilla(ResourceLocation.withDefaultNamespace("hotbar")));
        assertFalse(ForgeOverlays.isVanilla(ResourceLocation.fromNamespaceAndPath("mod", "hotbar")));
        assertNull(ForgeOverlays.elementOf(VanillaGuiOverlay.DEBUG_TEXT.id()));
        // each element once, VIGNETTE..PORTAL sharing MISC_OVERLAYS
        List<String> e = ForgeOverlays.elements();
        assertEquals(e.size(), e.stream().distinct().count());
        assertTrue(e.contains("MISC_OVERLAYS") && e.contains("INFO_BAR") && e.contains("STATUS_EFFECTS"));
    }

    @Test
    void overlaysRegisterInOrderWithTheirAnchors() {
        int before = ForgeOverlays.registered().size();
        IGuiOverlay none = (Gui gui, GuiGraphics g, float partial, int w, int h) -> { };
        RegisterGuiOverlaysEvent event = new RegisterGuiOverlaysEvent("testmod");
        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "hearts", none);
        event.registerBelowAll("under", none);
        List<ForgeOverlays.Registered> now = ForgeOverlays.registered();
        assertEquals(before + 2, now.size());
        ForgeOverlays.Registered hearts = now.get(before), under = now.get(before + 1);
        assertEquals("testmod:hearts", hearts.overlay().id().toString());
        assertEquals(VanillaGuiOverlay.PLAYER_HEALTH.id(), hearts.anchor());
        assertTrue(hearts.above());
        assertNull(under.anchor());
        assertFalse(under.above());
    }

    @Test
    void overlayPreCanBeCancelled() {
        ForgeEventBus bus = new ForgeEventBus(null, true);
        List<String> seen = new ArrayList<>();
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, RenderGuiOverlayEvent.Pre.class, e -> {
            seen.add(e.getOverlay().id().getPath());
            if (e.getOverlay() == VanillaGuiOverlay.HOTBAR.type()) e.setCanceled(true);
        });
        assertTrue(bus.post(new RenderGuiOverlayEvent.Pre(null, null, 0.5F, VanillaGuiOverlay.HOTBAR.type())));
        assertFalse(bus.post(new RenderGuiOverlayEvent.Pre(null, null, 0.5F, VanillaGuiOverlay.CROSSHAIR.type())));
        assertEquals(List.of("hotbar", "crosshair"), seen);
    }

    @Test
    void keyConflictContexts() {
        assertTrue(KeyConflictContext.UNIVERSAL.conflicts(KeyConflictContext.GUI));
        assertTrue(KeyConflictContext.GUI.conflicts(KeyConflictContext.GUI));
        assertFalse(KeyConflictContext.GUI.conflicts(KeyConflictContext.IN_GAME));
        assertTrue(KeyConflictContext.UNIVERSAL.isActive());
    }
}
