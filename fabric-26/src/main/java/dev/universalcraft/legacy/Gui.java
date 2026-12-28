package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.fml.common.network.IGuiHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;

/** openGui and the mods' GUI handlers: the server's half is a menu of the game. */
public final class Gui {
    private static final Map<Object, IGuiHandler> HANDLERS = new HashMap<>();

    public static void register(Object mod, IGuiHandler handler) {
        HANDLERS.put(mod, handler);
    }

    public static java.util.Set<Object> mods() {
        return java.util.Set.copyOf(HANDLERS.keySet());
    }

    /** The menu a mod's handler gives for this id, or null. */
    public static PeerMenu create(Object mod, int id, int containerId, Player player, Level world, int x, int y, int z) {
        IGuiHandler handler = HANDLERS.get(mod);
        if (handler == null) return null;
        PeerMenu.NEXT_ID.set(containerId);
        try {
            return handler.getServerGuiElement(id, player, world, x, y, z) instanceof Container container ? container.menu : null;
        } finally {
            PeerMenu.NEXT_ID.set(0);
        }
    }

    public static void open(Player player, Object mod, int id, Level world, int x, int y, int z) {
        if (!(player instanceof ServerPlayer)) return;
        player.openMenu(new SimpleMenuProvider((containerId, inventory, who) -> create(mod, id, containerId, who, world, x, y, z),
                Component.empty()));
    }
}
