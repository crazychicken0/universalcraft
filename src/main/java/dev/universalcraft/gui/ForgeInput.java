package dev.universalcraft.gui;

import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;

/** Forge's client registration events and the use-key event. */
public final class ForgeInput {
    private ForgeInput() {}

    /**
     * Before client setup, as Forge posts them while the game starts: key mappings, then HUD overlays, whose wrappers
     * go onto Fabric API's HUD only when some Forge mod was converted.
     */
    public static void beforeClientSetup() {
        if (ForgeMods.all().values().stream().noneMatch(m -> m instanceof FMLModContainer)) return;
        ForgeMods.post(mod -> new RegisterKeyMappingsEvent());
        ForgeMods.post(mod -> new RegisterGuiOverlaysEvent(mod.getModId()));
        S33Tooltips.register();
        ForgeHud.install();
    }

    /** Minecraft.startUseItem reaching a hand: true if a listener cancelled, which ends startUseItem. */
    public static boolean useCancelled(Minecraft mc, InteractionHand hand) {
        InputEvent.InteractionKeyMappingTriggered e = new InputEvent.InteractionKeyMappingTriggered(1, mc.options.keyUse, hand);
        if (!MinecraftForge.EVENT_BUS.post(e)) return false;
        if (e.shouldSwingHand() && mc.player != null) ForgeKeys.swing(mc, hand);
        return true;
    }
}
