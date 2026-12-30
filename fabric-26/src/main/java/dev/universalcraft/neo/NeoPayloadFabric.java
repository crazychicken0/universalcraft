package dev.universalcraft.neo;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Bridges NeoForge's {@code RegisterPayloadHandlersEvent} (recorded by {@code NetworkRegistry} in the carried
 * NeoForge classes jar) to Fabric's networking API on 26.4.
 */
public final class NeoPayloadFabric {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final List<Registered> REGISTERED = new ArrayList<>();
    private static final Set<String> TYPE_REGISTERED = ConcurrentHashMap.newKeySet();
    private static final Set<String> SERVER_RECEIVERS = ConcurrentHashMap.newKeySet();
    private static final Set<String> CLIENT_RECEIVERS = ConcurrentHashMap.newKeySet();
    private static boolean collected;
    private static Class<?> contextInterface;
    private static Method handleMethod;

    record Registered(
            CustomPacketPayload.Type<CustomPacketPayload> type,
            StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload> codec,
            Object handler,
            NeoPayloadRegistry.Protocol protocol,
            NeoPayloadRegistry.Direction direction,
            boolean mainThread,
            boolean optional) { }

    private NeoPayloadFabric() { }

    /** Posts RegisterPayloadHandlersEvent, registers Fabric payload types, and installs server receivers. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void registerServer() {
        if (collected) return;
        collected = true;
        NeoComplexSpawn.registerServer();
        ClassLoader loader = NeoPayloadFabric.class.getClassLoader();
        Class<?> eventClass;
        try {
            eventClass = Class.forName("net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent", true, loader);
            contextInterface = Class.forName("net.neoforged.neoforge.network.handling.IPayloadContext", true, loader);
            Class<?> handlerInterface = Class.forName("net.neoforged.neoforge.network.handling.IPayloadHandler", true, loader);
            handleMethod = handlerInterface.getMethod("handle", CustomPacketPayload.class, contextInterface);
        } catch (ClassNotFoundException e) {
            LOG.debug("No NeoForge payload event classes present; skipping payload registration");
            return;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to inspect NeoForge payload interfaces", e);
        }

        // Post RegisterPayloadHandlersEvent to every converted mod on its mod event bus.
        NeoMods.post(mod -> {
            try {
                return (Event & IModBusEvent) eventClass.getConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to create RegisterPayloadHandlersEvent", e);
            }
        });

        readRegistrations(loader);
        int playCount = 0;
        int configCount = 0;
        for (Registered reg : REGISTERED) {
            registerType(reg);
            registerServerReceiver(reg);
            if (reg.protocol() == NeoPayloadRegistry.Protocol.PLAY) playCount++;
            else configCount++;
        }
        if (playCount > 0 || configCount > 0) {
            LOG.info("UniversalCraft: registered {} play and {} configuration NeoForge payloads with Fabric networking",
                    playCount, configCount);
        }
    }

    /** Installs clientbound receivers for every payload collected during {@link #registerServer()}. */
    public static synchronized void registerClient() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
        if (!collected) registerServer();
        NeoComplexSpawn.registerClient();
        for (Registered reg : REGISTERED) {
            if (!reg.direction().allowsClientbound()) continue;
            String key = reg.protocol() + ":" + reg.type().id();
            if (!CLIENT_RECEIVERS.add(key)) continue;
            NeoPayloadFabricClient.registerReceiver(reg);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void readRegistrations(ClassLoader loader) {
        try {
            Class<?> registryClass = Class.forName("net.neoforged.neoforge.network.registration.NetworkRegistry", true, loader);
            Field field = registryClass.getDeclaredField("PAYLOAD_REGISTRATIONS");
            field.setAccessible(true);
            Map<?, ?> byProtocol = (Map<?, ?>) field.get(null);
            for (Map.Entry<?, ?> protocolEntry : byProtocol.entrySet()) {
                Object protoKey = protocolEntry.getKey();
                if (!(protoKey instanceof ConnectionProtocol cp)) continue;
                NeoPayloadRegistry.Protocol protocol;
                if (cp == ConnectionProtocol.PLAY) protocol = NeoPayloadRegistry.Protocol.PLAY;
                else if (cp == ConnectionProtocol.CONFIGURATION) protocol = NeoPayloadRegistry.Protocol.CONFIGURATION;
                else {
                    LOG.warn("UniversalCraft: ignoring NeoForge payloads for unsupported protocol {}", cp);
                    continue;
                }
                Map<?, ?> payloads = (Map<?, ?>) protocolEntry.getValue();
                for (Object rawReg : payloads.values()) {
                    Class<?> regClass = rawReg.getClass();
                    CustomPacketPayload.Type<CustomPacketPayload> type =
                            (CustomPacketPayload.Type<CustomPacketPayload>) regClass.getMethod("type").invoke(rawReg);
                    StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload> codec =
                            (StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>) regClass.getMethod("codec").invoke(rawReg);
                    Object handler = regClass.getMethod("handler").invoke(rawReg);
                    Optional<?> flowOpt = (Optional<?>) regClass.getMethod("flow").invoke(rawReg);
                    String flowName = flowOpt.isPresent() ? ((PacketFlow) flowOpt.get()).name() : null;
                    NeoPayloadRegistry.Direction direction = NeoPayloadRegistry.directionOf(flowName);
                    boolean optional = (boolean) regClass.getMethod("optional").invoke(rawReg);
                    boolean mainThread = handler != null && handler.getClass().getName().endsWith("MainThreadPayloadHandler");
                    Registered reg = new Registered(type, codec, handler, protocol, direction, mainThread, optional);
                    REGISTERED.add(reg);
                    NeoPayloadRegistry.record(new NeoPayloadRegistry.Entry(
                            type.id().toString(), protocol, direction, mainThread, optional));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to read NeoForge NetworkRegistry.PAYLOAD_REGISTRATIONS", e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerType(Registered reg) {
        Identifier id = reg.type().id();
        if (reg.protocol() == NeoPayloadRegistry.Protocol.PLAY) {
            if (reg.direction().allowsClientbound() && TYPE_REGISTERED.add("PLAY:S2C:" + id)) {
                PayloadTypeRegistry.clientboundPlay().register(reg.type(), reg.codec());
            }
            if (reg.direction().allowsServerbound() && TYPE_REGISTERED.add("PLAY:C2S:" + id)) {
                PayloadTypeRegistry.serverboundPlay().register(reg.type(), reg.codec());
            }
        } else {
            StreamCodec configCodec = reg.codec();
            if (reg.direction().allowsClientbound() && TYPE_REGISTERED.add("CONFIG:S2C:" + id)) {
                PayloadTypeRegistry.clientboundConfiguration().register(reg.type(), configCodec);
            }
            if (reg.direction().allowsServerbound() && TYPE_REGISTERED.add("CONFIG:C2S:" + id)) {
                PayloadTypeRegistry.serverboundConfiguration().register(reg.type(), configCodec);
            }
        }
    }

    private static void registerServerReceiver(Registered reg) {
        if (!reg.direction().allowsServerbound()) return;
        String key = reg.protocol() + ":" + reg.type().id();
        if (!SERVER_RECEIVERS.add(key)) return;
        if (reg.protocol() == NeoPayloadRegistry.Protocol.PLAY) {
            ServerPlayNetworking.registerGlobalReceiver(reg.type(), (payload, ctx) -> {
                MinecraftServer server = ctx.server();
                Object neoCtx = createContext(
                        ctx.player(),
                        ctx.responseSender(),
                        null,
                        ctx.player() != null ? ctx.player().connection : null,
                        PacketFlow.SERVERBOUND,
                        ConnectionProtocol.PLAY,
                        server,
                        server.isSameThread());
                dispatch("server", reg, payload, neoCtx, server);
            });
        } else {
            ServerConfigurationNetworking.registerGlobalReceiver(reg.type(), (payload, ctx) -> {
                MinecraftServer server = ctx.server();
                ServerConfigurationPacketListenerImpl listener = ctx.packetListener();
                Object neoCtx = createContext(
                        null,
                        ctx.responseSender(),
                        listener,
                        listener,
                        PacketFlow.SERVERBOUND,
                        ConnectionProtocol.CONFIGURATION,
                        server,
                        server.isSameThread());
                dispatch("server", reg, payload, neoCtx, server);
            });
        }
    }

    static void dispatch(String side, Registered reg, CustomPacketPayload payload, Object neoCtx, Executor mainThread) {
        String id = reg.type().id().toString();
        if (NeoPayloadRegistry.shouldLogReceive(id, side)) {
            LOG.info("UniversalCraft: {} received NeoForge payload {} ({})", side, id, reg.protocol());
        }
        if (reg.handler() == null) return;
        try {
            handleMethod.invoke(reg.handler(), payload, neoCtx);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            LOG.error("UniversalCraft: {} failed handling NeoForge payload {}", side, id, cause);
        }
    }

    static Object createContext(
            Player player,
            PacketSender responseSender,
            ServerConfigurationPacketListenerImpl configListener,
            Object rawListener,
            PacketFlow flow,
            ConnectionProtocol protocol,
            Executor mainExecutor,
            boolean onMainThread) {
        return Proxy.newProxyInstance(
                contextInterface.getClassLoader(),
                new Class<?>[] { contextInterface },
                (proxy, method, args) -> switch (method.getName()) {
                    case "player" -> player;
                    case "listener" -> rawListener;
                    case "connection" -> findConnection(rawListener);
                    case "reply" -> {
                        if (args != null && args.length == 1 && args[0] instanceof CustomPacketPayload p) {
                            responseSender.sendPacket(p);
                        }
                        yield null;
                    }
                    case "disconnect" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Component reason) {
                            responseSender.disconnect(reason);
                        }
                        yield null;
                    }
                    case "enqueueWork" -> enqueueWork(mainExecutor, onMainThread, args != null && args.length == 1 ? args[0] : null);
                    case "flow" -> flow;
                    case "protocol" -> protocol;
                    case "handle" -> {
                        if (args != null && args.length == 1 && args[0] instanceof CustomPacketPayload p) {
                            handleLocal(p, proxy, protocol, flow, mainExecutor);
                        }
                        yield null;
                    }
                    case "finishCurrentTask" -> {
                        if (configListener != null && args != null && args.length == 1 && args[0] instanceof ConfigurationTask.Type taskType) {
                            finishConfigTask(configListener, taskType);
                        }
                        yield null;
                    }
                    case "channelHandlerContext" -> null;
                    case "toString" -> "NeoPayloadContext[" + protocol + "," + flow + "]";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                    default -> null;
                });
    }

    private static CompletableFuture<?> enqueueWork(Executor executor, boolean onMainThread, Object work) {
        if (work instanceof Runnable r) {
            if (onMainThread) {
                r.run();
                return CompletableFuture.completedFuture(null);
            }
            return CompletableFuture.runAsync(r, executor);
        }
        if (work instanceof Supplier<?> s) {
            if (onMainThread) {
                return CompletableFuture.completedFuture(s.get());
            }
            return CompletableFuture.supplyAsync(s, executor);
        }
        return CompletableFuture.completedFuture(null);
    }

    private static void handleLocal(CustomPacketPayload payload, Object neoCtx, ConnectionProtocol protocol, PacketFlow flow, Executor executor) {
        NeoPayloadRegistry.Protocol proto = protocol == ConnectionProtocol.CONFIGURATION
                ? NeoPayloadRegistry.Protocol.CONFIGURATION : NeoPayloadRegistry.Protocol.PLAY;
        String id = payload.type().id().toString();
        for (Registered reg : REGISTERED) {
            if (reg.protocol() != proto) continue;
            if (!reg.type().id().toString().equals(id)) continue;
            boolean ok = flow == PacketFlow.CLIENTBOUND ? reg.direction().allowsClientbound() : reg.direction().allowsServerbound();
            if (ok) {
                dispatch(flow == PacketFlow.CLIENTBOUND ? "client" : "server", reg, payload, neoCtx, executor);
                return;
            }
        }
    }

    private static void finishConfigTask(ServerConfigurationPacketListenerImpl listener, ConfigurationTask.Type taskType) {
        try {
            Method m = ServerConfigurationPacketListenerImpl.class.getDeclaredMethod("finishCurrentTask", ConfigurationTask.Type.class);
            m.setAccessible(true);
            m.invoke(listener, taskType);
        } catch (ReflectiveOperationException e) {
            LOG.error("UniversalCraft: failed to finish configuration task {}", taskType, e);
        }
    }

    private static Connection findConnection(Object listener) {
        if (listener == null) return null;
        for (Class<?> c = listener.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("connection");
                f.setAccessible(true);
                if (f.get(listener) instanceof Connection conn) return conn;
            } catch (NoSuchFieldException | IllegalAccessException ignored) { }
        }
        return null;
    }

    public static void logSend(String side, CustomPacketPayload payload) {
        String id = payload.type().id().toString();
        if (NeoPayloadRegistry.shouldLogSend(id, side)) {
            LOG.info("UniversalCraft: {} sent NeoForge payload {}", side, id);
        }
    }
}
