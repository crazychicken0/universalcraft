package dev.universalcraft.forge;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.network.NetworkDirection;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Forge's menus with extra data. IForgeMenuType.create makes a game menu type whose factory is the mod's
 * IContainerFactory; NetworkHooks.openScreen opens the menu as the game does (ServerPlayer.openMenu, which also closes
 * the menu open before), and the data goes in the same bundle as the game's open screen packet, just before it
 * (T7OpenMenuMixin). On the client the game makes the menu through the type, which hands the factory that data, as
 * Forge's client did; a menu opened without data gets null, as in Forge.
 */
public final class ForgeMenus {
    public static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath("universalcraft", "menu_data");
    private static final CustomPacketPayload.Type<ForgeNetwork.Payload> TYPE = new CustomPacketPayload.Type<>(CHANNEL);
    private static final ThreadLocal<Opening> OPENING = new ThreadLocal<>();
    /** On the client: the data of the menu whose open screen packet is on its way, by container id. */
    private static final Map<Integer, byte[]> ARRIVED = new ConcurrentHashMap<>();

    private ForgeMenus() { }

    private record Opening(ServerPlayer player, byte[] data) { }

    public static void open() {
        ForgeNetwork.open(CHANNEL, ForgeMenus::receive);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
        try {
            Constructor<?> made = null;
            for (Constructor<?> c : MenuType.class.getDeclaredConstructors()) if (c.getParameterCount() == 2) made = c;
            if (made == null) throw new IllegalStateException("no MenuType constructor");
            Class<?> supplier = made.getParameterTypes()[0];
            // The game's MenuSupplier is not public, so its factory is a proxy, made in that interface's package.
            Object s = Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[] {supplier}, (proxy, m, args) -> {
                if (m.getDeclaringClass() == Object.class) {
                    return switch (m.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        default -> "menu factory " + factory;
                    };
                }
                int id = (Integer) args[0];
                Inventory inv = (Inventory) args[1];
                return factory.create(id, inv, dataFor(id, inv));
            });
            made.setAccessible(true);
            return (MenuType<T>) made.newInstance(s, FeatureFlags.DEFAULT_FLAGS);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot make a menu type", e);
        }
    }

    /** NetworkHooks.openScreen(player, provider, writer). */
    public static void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> writer) {
        if (player.level().isClientSide()) return;
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        writer.accept(buf);
        if (buf.readableBytes() > 32600) throw new IllegalArgumentException("Invalid PacketBuffer for openGui, found " + buf.readableBytes() + " bytes");
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        OPENING.set(new Opening(player, data));
        try {
            player.openMenu(provider);
        } finally {
            OPENING.remove();
        }
    }

    /** The payload to send before this player's open screen packet, while NetworkHooks opens a menu, else null. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Packet<ClientGamePacketListener> payloadFor(ServerPlayer player, int containerId) {
        Opening o = OPENING.get();
        if (o == null || o.player() != player || !ServerPlayNetworking.canSend(player, TYPE)) return null;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(containerId);
        buf.writeBytes(o.data());
        byte[] all = new byte[buf.readableBytes()];
        buf.readBytes(all);
        return (Packet) ServerPlayNetworking.createS2CPacket(new ForgeNetwork.Payload(TYPE, all));
    }

    private static void receive(byte[] data, NetworkDirection direction, ServerPlayer sender, RegistryAccess registries) {
        if (direction != NetworkDirection.PLAY_TO_CLIENT) return;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int id = buf.readVarInt();
        byte[] rest = new byte[buf.readableBytes()];
        buf.readBytes(rest);
        ARRIVED.clear();
        ARRIVED.put(id, rest);
    }

    /** The data the server sent for this menu, on the client; null on the server or without any. */
    private static FriendlyByteBuf dataFor(int id, Inventory inv) {
        if (!inv.player.level().isClientSide()) return null;
        byte[] data = ARRIVED.remove(id);
        return data == null ? null : new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), inv.player.registryAccess());
    }
}