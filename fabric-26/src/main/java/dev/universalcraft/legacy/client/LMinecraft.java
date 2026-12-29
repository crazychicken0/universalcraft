package dev.universalcraft.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import java.io.File;

/** The members of 1.12.2's Minecraft that mods read. */
public final class LMinecraft {
    public static Minecraft func_71410_x() {
        return Minecraft.getInstance();
    }

    public static FontRenderer field_71466_p(Minecraft minecraft) {
        return FontRenderer.INSTANCE;
    }

    public static LocalPlayer field_71439_g(Minecraft minecraft) {
        return minecraft.player;
    }

    public static ClientLevel field_71441_e(Minecraft minecraft) {
        return minecraft.level;
    }

    public static GuiScreen field_71462_r(Minecraft minecraft) {
        return minecraft.gui.screen() instanceof PeerScreens.Peer peer ? peer.old() : null;
    }

    public static File field_71412_D(Minecraft minecraft) {
        return minecraft.gameDirectory;
    }

    public static boolean field_71415_G(Minecraft minecraft) {
        return minecraft.gui.screen() == null;
    }

    public static TextureManager func_110434_K(Minecraft minecraft) {
        return TextureManager.INSTANCE;
    }

    public static RenderItem func_175599_af(Minecraft minecraft) {
        return RenderItem.INSTANCE;
    }

    public static void func_147108_a(Minecraft minecraft, GuiScreen screen) {
        if (screen == null) minecraft.gui.setScreen(null);
        else PeerScreens.open(screen);
    }

    public static boolean func_71356_B(Minecraft minecraft) {
        return minecraft.hasSingleplayerServer();
    }
}
