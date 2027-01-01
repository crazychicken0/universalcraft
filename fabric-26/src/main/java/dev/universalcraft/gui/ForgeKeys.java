package dev.universalcraft.gui;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.impl.client.keymapping.KeyMappingExtensions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

/**
 * Key mappings that Forge mods register, for 26.4, whose Fabric API has conflict contexts: Forge's three are its
 * IN_GAME, IN_SCREEN and ALL; a mod's own context is asked directly.
 */
public final class ForgeKeys {
    private ForgeKeys() {}

    public static void register(KeyMapping key, IKeyConflictContext context) {
        KeyMappingHelper.registerKeyMapping(key, of(context));
    }

    /** Fabric's registration helper sets this same field. Registering a mapping twice would be an error. */
    public static void updateContext(KeyMapping key, IKeyConflictContext context) {
        ((KeyMappingExtensions) key).fabric_setContext(of(context));
    }

    static KeyMappingContext of(IKeyConflictContext context) {
        if (context == null || context == KeyConflictContext.UNIVERSAL) return KeyMappingContext.ALL;
        if (context == KeyConflictContext.IN_GAME) return KeyMappingContext.IN_GAME;
        if (context == KeyConflictContext.GUI) return KeyMappingContext.IN_SCREEN;
        return new KeyMappingContext() {
            @Override public boolean isActive(Minecraft mc) { return context.isActive(); }

            @Override public boolean conflicts(KeyMappingContext other) {
                return other == this || other == KeyMappingContext.ALL;
            }
        };
    }

    public static boolean screenOpen() { return Minecraft.getInstance().gui.screen() != null; }

    /** Swings a hand as startUseItem does: with the held item's interaction animation. */
    public static void swing(Minecraft mc, net.minecraft.world.InteractionHand hand) {
        mc.player.swing(hand, mc.player.getItemInHand(hand).getInteractAnimation(), false);
    }

    /** An item's count and bar in a GUI. */
    public static void itemDecorations(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.world.item.ItemStack stack, int x, int y) {
        g.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** F1: the HUD is hidden. */
    public static boolean hudHidden(Minecraft mc) { return mc.gui.hud.isHidden(); }
}
