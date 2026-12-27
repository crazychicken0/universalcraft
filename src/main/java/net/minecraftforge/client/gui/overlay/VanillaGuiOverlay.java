// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;

/**
 * Forge 1.20.1's names for the game's own HUD parts, in Forge's drawing order. Each is drawn here by the Fabric API HUD
 * element named in {@link #fabricElement} (several Forge parts share one element where the game draws them together);
 * dev.universalcraft.gui.ForgeHud posts RenderGuiOverlayEvent around that element. DEBUG_TEXT and FPS_GRAPH have no
 * HUD element (the debug screen is drawn apart), so no events are posted for them.
 */
public enum VanillaGuiOverlay {
    VIGNETTE("vignette", "MISC_OVERLAYS"),
    SPYGLASS("spyglass", "MISC_OVERLAYS"),
    HELMET("helmet", "MISC_OVERLAYS"),
    FROSTBITE("frostbite", "MISC_OVERLAYS"),
    PORTAL("portal", "MISC_OVERLAYS"),
    HOTBAR("hotbar", "HOTBAR"),
    CROSSHAIR("crosshair", "CROSSHAIR"),
    BOSS_EVENT_PROGRESS("boss_event_progress", "BOSS_BAR"),
    PLAYER_HEALTH("player_health", "HEALTH_BAR"),
    ARMOR_LEVEL("armor_level", "ARMOR_BAR"),
    FOOD_LEVEL("food_level", "FOOD_BAR"),
    AIR_LEVEL("air_level", "AIR_BAR"),
    MOUNT_HEALTH("mount_health", "MOUNT_HEALTH"),
    JUMP_BAR("jump_bar", "INFO_BAR"),
    EXPERIENCE_BAR("experience_bar", "INFO_BAR"),
    ITEM_NAME("item_name", "HELD_ITEM_TOOLTIP"),
    SLEEP_FADE("sleep_fade", "SLEEP"),
    POTION_ICONS("potion_icons", "STATUS_EFFECTS"),
    DEBUG_TEXT("debug_text", null),
    FPS_GRAPH("fps_graph", null),
    RECORD_OVERLAY("record_overlay", "OVERLAY_MESSAGE"),
    TITLE_TEXT("title_text", "TITLE_AND_SUBTITLE"),
    SUBTITLES("subtitles", "SUBTITLES"),
    SCOREBOARD("scoreboard", "SCOREBOARD"),
    CHAT_PANEL("chat_panel", "CHAT"),
    PLAYER_LIST("player_list", "PLAYER_LIST");

    private final ResourceLocation id;
    private final NamedGuiOverlay type;
    /** The field of Fabric API's VanillaHudElements that draws this part, or null. */
    public final String fabricElement;

    VanillaGuiOverlay(String id, String fabricElement) {
        this.id = ResourceLocation.withDefaultNamespace(id);
        this.fabricElement = fabricElement;
        this.type = new NamedGuiOverlay(this.id, (gui, graphics, partialTick, w, h) -> {
            throw new UnsupportedOperationException("UniversalCraft: the game draws " + this.id
                    + " through Fabric API's HUD; it cannot be drawn on its own");
        });
    }

    public ResourceLocation id() { return id; }

    public NamedGuiOverlay type() { return type; }
}
