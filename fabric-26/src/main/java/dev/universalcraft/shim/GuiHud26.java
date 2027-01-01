package dev.universalcraft.shim;

import dev.universalcraft.render.mixin.client.RecipeToastAccess;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.net.URI;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;

/** 26.4 screen and HUD members that moved (gui2-26.rules). */
public final class GuiHud26 {
    private GuiHud26() {}

    /** Gui.getGuiTicks(): the HUD moved from Gui (now the screen manager, still Minecraft.gui) into Gui.hud. */
    public static int guiTicks(Gui gui) { return gui.hud.getGuiTicks(); }

    /** Minecraft.getToastManager(): the toasts moved to Minecraft.gui. */
    public static ToastManager toastManager(Minecraft mc) { return mc.gui.toastManager(); }

    /** Previously the toast kept its queued recipe entries in the recipes field. */
    public static List<?> recipeToastEntries(RecipeToast toast) {
        return ((RecipeToastAccess) toast).universalcraft$recipeItems();
    }

    /**
     * new ConfirmLinkScreen(callback, url, trusted): the link is a URI now. The old screen showed any string; one that
     * is not a URI cannot be shown here and is refused with the parse error.
     */
    public static ConfirmLinkScreen confirmLink(BooleanConsumer callback, String url, boolean trusted) {
        return new ConfirmLinkScreen(callback, URI.create(url), trusted);
    }
}
