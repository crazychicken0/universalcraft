package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.fml.common.network.IGuiHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;

/** openGui and the mods' GUI handlers: the server gives a menu of the game, the client the screen over it. */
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
        if (handler == null) {
            warn("no GUI handler is registered for " + mod.getClass().getName() + ", screen " + id);
            return null;
        }
        PeerMenu.NEXT_ID.set(containerId);
        try {
            Object element = handler.getServerGuiElement(id, player, world, x, y, z);
            if (element instanceof Container container) return container.menu;
            warn("the GUI handler of " + mod.getClass().getName() + " gave " + element + " for screen " + id);
            return null;
        } finally {
            PeerMenu.NEXT_ID.set(0);
        }
    }

    private static void warn(String why) {
        org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: a 1.12.2 screen did not open: {}", why);
    }

    /** What the client needs to ask its own half of the handler for the same screen. */
    public record Opening(String mod, int id, int x, int y, int z) {
        static final StreamCodec<RegistryFriendlyByteBuf, Opening> CODEC = StreamCodec.of((buf, o) -> {
            buf.writeUtf(o.mod);
            buf.writeVarInt(o.id);
            buf.writeInt(o.x);
            buf.writeInt(o.y);
            buf.writeInt(o.z);
        }, buf -> new Opening(buf.readUtf(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readInt()));
    }

    /** Set by the client: shows a screen a handler gave without a menu. */
    private static java.util.function.Consumer<Object> screens;

    public static void screens(java.util.function.Consumer<Object> show) {
        screens = show;
    }

    static PeerMenu clientMenu(int containerId, Player player, Opening opening) {
        Container container = null;
        Object screen = null;
        for (var e : HANDLERS.entrySet()) {
            if (!e.getKey().getClass().getName().equals(opening.mod)) continue;
            PeerMenu.NEXT_ID.set(containerId);
            try {
                screen = e.getValue().getClientGuiElement(opening.id, player, player.level(), opening.x, opening.y, opening.z);
                if (screen instanceof dev.universalcraft.legacy.client.GuiContainer gui) container = gui.field_147002_h;
                else if (e.getValue().getServerGuiElement(opening.id, player, player.level(), opening.x, opening.y, opening.z) instanceof Container c) container = c;
            } finally {
                PeerMenu.NEXT_ID.set(0);
            }
        }
        if (container == null) throw new IllegalStateException("no 1.12.2 container for GUI " + opening.id + " of " + opening.mod);
        container.screen = screen;
        return container.menu;
    }

    public static void open(Player player, Object mod, int id, Level world, int x, int y, int z) {
        if (!(player instanceof ServerPlayer)) {
            // the client's own call: only a screen without a menu is opened here, the others arrive with the server's menu
            IGuiHandler handler = HANDLERS.get(mod);
            if (handler != null && screens != null && handler.getServerGuiElement(id, player, world, x, y, z) == null)
                screens.accept(handler.getClientGuiElement(id, player, world, x, y, z));
            return;
        }
        player.openMenu(new ExtendedMenuProvider<Opening>() {
            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player who) {
                return create(mod, id, containerId, who, world, x, y, z);
            }

            @Override
            public Component getDisplayName() {
                return Component.empty();
            }

            @Override
            public Opening getScreenOpeningData(ServerPlayer who) {
                return new Opening(mod.getClass().getName(), id, x, y, z);
            }
        });
    }
}
