package dev.universalcraft.legacy.game;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class LPlayer {
    public static Component func_145748_c_(Player p) {
        return p.getDisplayName();
    }

    public static String func_70005_c_(Player p) {
        return p.getGameProfile().name();
    }

    public static net.minecraft.world.phys.Vec3 func_174824_e(Player p, float partial) {
        return p.getEyePosition(partial);
    }

    public static net.minecraft.world.phys.Vec3 func_70040_Z(Player p) {
        return p.getLookAngle();
    }

    public static boolean func_70608_bn(Player p) {
        return p.isSleeping();
    }

    public static net.minecraft.world.entity.item.ItemEntity func_146097_a(Player p, net.minecraft.world.item.ItemStack stack, boolean around, boolean trace) {
        return p.drop(stack, trace, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    public static boolean func_175151_a(Player p, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction side, net.minecraft.world.item.ItemStack stack) {
        return p.mayUseItemAt(pos, side, stack);
    }

    public static void func_184598_c(Player p, net.minecraft.world.InteractionHand hand) {
        p.startUsingItem(hand);
    }

    public static void func_71053_j(Player p) {
        if (p instanceof net.minecraft.server.level.ServerPlayer server) server.closeContainer();
    }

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
