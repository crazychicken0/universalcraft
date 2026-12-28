package dev.universalcraft.legacy.game;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class LPlayer {
    public static boolean func_184812_l_(Player p) {
        return p.isCreative();
    }

    public static Inventory field_71071_by(Player p) {
        return p.getInventory();
    }

    public static void func_146105_b(Player p, Component message, boolean actionBar) {
        if (actionBar) p.sendOverlayMessage(message);
        else p.sendSystemMessage(message);
    }

    public static void func_145747_a(Player p, Component message) {
        p.sendSystemMessage(message);
    }

    public static void openGui(Player p, Object mod, int id, Level world, int x, int y, int z) {
        dev.universalcraft.legacy.Gui.open(p, mod, id, world, x, y, z);
    }
}
