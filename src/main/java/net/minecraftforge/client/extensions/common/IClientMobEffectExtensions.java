package net.minecraftforge.client.extensions.common;

import dev.universalcraft.client27.ClientEffects;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Forge's client extensions of a mob effect, written from Forge's signatures. An effect supplies its own through
 * MobEffect.initializeClient, which UniversalCraft adds to MobEffect and asks once, the first time the effect is drawn
 * (Forge asked in the constructor; an effect's answer does not depend on when it is asked). The HUD and the inventory's
 * effect list ask them where Forge's patches did (client27 mixins).
 *
 * <p>Forge handed renderInventoryIcon and renderInventoryText the inventory screen, an EffectRenderingInventoryScreen.
 * Since 1.21.2 the game draws the list with an EffectsInInventory, which the old class's id stands for after
 * translation, so that is what they are handed.
 */
public interface IClientMobEffectExtensions {
    IClientMobEffectExtensions DEFAULT = new IClientMobEffectExtensions() { };

    static IClientMobEffectExtensions of(MobEffectInstance instance) {
        return of(instance.getEffect().value());
    }

    static IClientMobEffectExtensions of(MobEffect effect) {
        return ClientEffects.extensions(effect);
    }

    /** Whether the effect is listed in the inventory. */
    default boolean isVisibleInInventory(MobEffectInstance instance) {
        return true;
    }

    /** Whether the effect is shown on the HUD. */
    default boolean isVisibleInGui(MobEffectInstance instance) {
        return true;
    }

    /** Draws the icon in the inventory's list; true if it did, so the game's icon is left out. */
    default boolean renderInventoryIcon(MobEffectInstance instance, EffectsInInventory screen, GuiGraphics guiGraphics, int x, int y, int blitOffset) {
        return false;
    }

    /** Draws the name and duration in the inventory's list; true if it did, so the game's text is left out. */
    default boolean renderInventoryText(MobEffectInstance instance, EffectsInInventory screen, GuiGraphics guiGraphics, int x, int y, int blitOffset) {
        return false;
    }

    /** Draws the icon on the HUD over its background; true if it did, so the game's icon is left out. */
    default boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics guiGraphics, int x, int y, float z, float alpha) {
        return false;
    }
}
