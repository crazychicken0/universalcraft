package dev.universalcraft.gui;

import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;

/**
 * Forge's HUD overlays on Fabric API's HUD elements: the target-specific ForgeHud wraps every game element that a
 * VanillaGuiOverlay stands for, and adds the overlays mods registered, and both come here to post
 * RenderGuiOverlayEvent.Pre (cancelling skips the overlay and its Post) and Post around the drawing.
 *
 * <p>Forge's ForgeGui also kept leftHeight and rightHeight: how far up from the bottom the next bar on each side of the
 * hotbar goes. Both start at 39 each frame and the game's own bars add what Forge 1.20.1's added when it drew them; mods
 * read and add to them (GuiForge). The game's bars here still place themselves as the game does, so a mod that moves
 * the health bar rows does not move the game's armour bar.
 */
public final class ForgeOverlays {
    private ForgeOverlays() {}

    /** An overlay a mod registered: placed above or below {@code anchor} (a VanillaGuiOverlay or registered id), or all if null. */
    public record Registered(NamedGuiOverlay overlay, ResourceLocation anchor, boolean above) { }

    private static final List<Registered> REGISTERED = new ArrayList<>();
    public static int leftHeight = 39;
    public static int rightHeight = 39;

    public static synchronized void register(ResourceLocation id, IGuiOverlay overlay, ResourceLocation anchor, boolean above) {
        REGISTERED.add(new Registered(new NamedGuiOverlay(id, overlay), anchor, above));
    }

    public static synchronized List<Registered> registered() { return List.copyOf(REGISTERED); }

    /** The Fabric API element (a VanillaHudElements field name) that draws the given Forge overlay, or null. */
    public static String elementOf(ResourceLocation forgeId) {
        for (VanillaGuiOverlay o : VanillaGuiOverlay.values()) if (o.id().equals(forgeId)) return o.fabricElement;
        return null;
    }

    public static boolean isVanilla(ResourceLocation forgeId) {
        for (VanillaGuiOverlay o : VanillaGuiOverlay.values()) if (o.id().equals(forgeId)) return true;
        return false;
    }

    /** The Fabric API elements that draw some VanillaGuiOverlay, each once. */
    public static List<String> elements() {
        List<String> out = new ArrayList<>();
        for (VanillaGuiOverlay o : VanillaGuiOverlay.values()) {
            if (o.fabricElement != null && !out.contains(o.fabricElement)) out.add(o.fabricElement);
        }
        return out;
    }

    /** At the start of each HUD frame. */
    public static void startFrame() {
        leftHeight = 39;
        rightHeight = 39;
    }

    private static boolean pre(NamedGuiOverlay o, GuiGraphics g, float partialTick) {
        try {
            return MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Pre(window(), g, partialTick, o));
        } catch (Exception | LinkageError e) {
            failed("a listener before the overlay " + o.id(), e);
            return false;
        }
    }

    private static void post(NamedGuiOverlay o, GuiGraphics g, float partialTick) {
        try {
            MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Post(window(), g, partialTick, o));
        } catch (Exception | LinkageError e) {
            failed("a listener after the overlay " + o.id(), e);
        }
    }

    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void failed(String what, Throwable e) {
        if (FAILED.add(what)) org.slf4j.LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: {} failed (logged once)", what, e);
    }

    private static Window window() { return Minecraft.getInstance().getWindow(); }

    /**
     * One of the game's HUD elements. Where it draws several Forge overlays at once (MISC_OVERLAYS: vignette, spyglass,
     * helmet, frostbite, portal; INFO_BAR: jump bar, experience bar) a Pre is posted for each; the element is drawn
     * unless every one was cancelled, and a Post follows for each one that was not.
     */
    public static void vanilla(String element, GuiGraphics g, float partialTick, Runnable draw) {
        List<VanillaGuiOverlay> parts = new ArrayList<>();
        for (VanillaGuiOverlay o : VanillaGuiOverlay.values()) if (element.equals(o.fabricElement)) parts.add(o);
        List<VanillaGuiOverlay> drawn = new ArrayList<>();
        for (VanillaGuiOverlay o : parts) if (!pre(o.type(), g, partialTick)) drawn.add(o);
        if (drawn.isEmpty()) return;
        draw.run();
        for (VanillaGuiOverlay o : drawn) {
            advance(o);
            post(o.type(), g, partialTick);
        }
    }

    /** An overlay a mod registered. */
    public static void custom(NamedGuiOverlay o, GuiGraphics g, float partialTick) {
        // A mod's overlay that failed once is not drawn again: it may leave the pose pushed every time.
        String name = "the overlay " + o.id();
        if (FAILED.contains(name) || pre(o, g, partialTick)) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            o.overlay().render(mc.gui, g, partialTick, g.guiWidth(), g.guiHeight());
        } catch (Exception | LinkageError e) {
            failed(name, e);
            return;
        }
        post(o, g, partialTick);
    }

    /** ForgeGui.shouldDrawSurvivalElements(). */
    public static boolean survival() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.canHurtPlayer() && mc.getCameraEntity() instanceof Player;
    }

    /** What Forge 1.20.1's own overlay added to leftHeight or rightHeight when it drew. */
    private static void advance(VanillaGuiOverlay o) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player) || ForgeKeys.hudHidden(mc)) return;
        switch (o) {
            case PLAYER_HEALTH -> {
                if (!survival()) return;
                int health = (int) Math.ceil(player.getHealth());
                float max = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), health);
                int absorb = (int) Math.ceil(player.getAbsorptionAmount());
                int rows = (int) Math.ceil((max + absorb) / 2.0F / 10.0F);
                int rowHeight = Math.max(10 - (rows - 2), 3);
                leftHeight += rows * rowHeight;
                if (rowHeight != 10) leftHeight += 10 - rowHeight;
            }
            case ARMOR_LEVEL -> { if (survival()) leftHeight += 10; }
            case FOOD_LEVEL -> {
                Entity vehicle = player.getVehicle();
                if (survival() && !(vehicle instanceof LivingEntity l && l.showVehicleHealth())) rightHeight += 10;
            }
            case AIR_LEVEL -> {
                if (survival() && (player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply())) rightHeight += 10;
            }
            case MOUNT_HEALTH -> {
                if (player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) {
                    int hearts = Math.min((int) (mount.getMaxHealth() + 0.5F) / 2, 30);
                    rightHeight += 10 * ((hearts + 9) / 10);
                }
            }
            default -> { }
        }
    }
}
