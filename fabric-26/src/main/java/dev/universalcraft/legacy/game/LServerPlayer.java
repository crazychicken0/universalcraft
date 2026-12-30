package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.Container;
import dev.universalcraft.legacy.PeerMenu;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class LServerPlayer {
    public static ServerLevel func_71121_q(ServerPlayer p) {
        return p.level();
    }

    public static Entity func_184187_bx(ServerPlayer p) {
        return p.getVehicle();
    }

    public static Container field_71070_bA(ServerPlayer p) {
        return p.containerMenu instanceof PeerMenu menu ? menu.old : null;
    }

    public static PlayerAdvancements func_192039_O(ServerPlayer p) {
        return p.getAdvancements();
    }
}
