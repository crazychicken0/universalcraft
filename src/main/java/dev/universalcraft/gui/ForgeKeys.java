package dev.universalcraft.gui;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.IKeyConflictContext;

/**
 * Key mappings that Forge mods register, and other client calls that differ by target, for 1.21.10 (fabric-26 has its own copy). This Fabric API has no conflict
 * contexts: the mapping is registered as any other, and its Forge context is kept by ForgeInput.
 */
public final class ForgeKeys {
    private ForgeKeys() {}

    public static void register(KeyMapping key, IKeyConflictContext context) {
        KeyBindingHelper.registerKeyBinding(key);
    }

    public static boolean screenOpen() { return Minecraft.getInstance().screen != null; }

    /** Swings a hand as the use key does. */
    public static void swing(Minecraft mc, net.minecraft.world.InteractionHand hand) { mc.player.swing(hand); }

    /** An item's count and bar in a GUI. */
    public static void itemDecorations(net.minecraft.client.gui.GuiGraphics g, net.minecraft.world.item.ItemStack stack, int x, int y) {
        g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** F1: the HUD is hidden. */
    public static boolean hudHidden(Minecraft mc) { return mc.options.hideGui; }
}
