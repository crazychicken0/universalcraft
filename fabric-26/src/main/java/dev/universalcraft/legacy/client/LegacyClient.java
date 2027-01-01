package dev.universalcraft.legacy.client;

import dev.universalcraft.legacy.Gui;
import dev.universalcraft.legacy.Net;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.MessageContext;
import dev.universalcraft.legacy.forge.fml.common.registry.EntityRegistry;
import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import dev.universalcraft.shim.NeoClientCalls;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import dev.universalcraft.legacy.PeerMenu;
import net.fabricmc.api.ClientModInitializer;

/** The client half of the layer: the screen of the menu that stands for every 1.12.2 container. */
public final class LegacyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (PeerMenu.type() == null) return;
        for (var type : EntityRegistry.mounts()) NeoClientCalls.registerEntityRenderer(type, NoopRenderer::new);
        dev.universalcraft.shim.GuiScreens.registerMenuScreen(PeerMenu.type(),
                (net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<PeerMenu, PeerScreens.Contained>) (menu, inventory, title) -> {
                    GuiContainer old = menu.old.screen instanceof GuiContainer screen ? screen : new Slots(menu.old);
                    return new PeerScreens.Contained(menu, inventory, title, old);
                });
        Net.toServerThrough(ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(Net.Message.TYPE, (payload, context) -> {
            Net.Message reply = Net.receive(payload, Side.CLIENT, new MessageContext(Side.CLIENT, null));
            if (reply != null) ClientPlayNetworking.send(reply);
        });
        Gui.screens(element -> {
            if (element instanceof GuiScreen screen && !(element instanceof GuiContainer)) PeerScreens.open(screen);
        });
    }

    /** For a menu whose mod gave no screen: the slots alone. */
    private static final class Slots extends GuiContainer {
        Slots(dev.universalcraft.legacy.Container container) {
            super(container);
        }

        @Override
        protected void func_146976_a(float partialTicks, int mouseX, int mouseY) {
            func_73734_a(field_147003_i, field_147009_r, field_147003_i + field_146999_f, field_147009_r + field_147000_g, 0xFFC6C6C6);
        }
    }
}
