package dev.universalcraft.neo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks NeoForge payloads registered through {@code RegisterPayloadHandlersEvent} so that {@code PacketDistributor}
 * and Fabric networking agree on what is registered, which directions it supports, and which warnings have been logged.
 */
public final class NeoPayloadRegistry {
    public enum Protocol {
        PLAY,
        CONFIGURATION
    }

    public enum Direction {
        CLIENTBOUND,
        SERVERBOUND,
        BIDIRECTIONAL;

        public boolean allowsClientbound() {
            return this == CLIENTBOUND || this == BIDIRECTIONAL;
        }

        public boolean allowsServerbound() {
            return this == SERVERBOUND || this == BIDIRECTIONAL;
        }
    }

    public record Entry(String id, Protocol protocol, Direction direction, boolean mainThread, boolean optional) { }

    private static final Map<String, Entry> PLAY = new ConcurrentHashMap<>();
    private static final Map<String, Entry> CONFIGURATION = new ConcurrentHashMap<>();
    private static final Set<String> WARNED_UNWIRED = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOGGED_RECV = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOGGED_SEND = ConcurrentHashMap.newKeySet();

    private NeoPayloadRegistry() { }

    public static void record(Entry entry) {
        map(entry.protocol()).put(entry.id(), entry);
    }

    public static Entry get(Protocol protocol, String id) {
        return map(protocol).get(id);
    }

    public static boolean isRegistered(Protocol protocol, String id, boolean clientbound) {
        Entry entry = map(protocol).get(id);
        if (entry == null) return false;
        return clientbound ? entry.direction().allowsClientbound() : entry.direction().allowsServerbound();
    }

    public static Collection<Entry> entries(Protocol protocol) {
        return List.copyOf(map(protocol).values());
    }

    public static Direction directionOf(String flowName) {
        if (flowName == null || flowName.isEmpty()) return Direction.BIDIRECTIONAL;
        return switch (flowName) {
            case "CLIENTBOUND" -> Direction.CLIENTBOUND;
            case "SERVERBOUND" -> Direction.SERVERBOUND;
            default -> throw new IllegalArgumentException("Unknown packet flow: " + flowName);
        };
    }

    public static Protocol protocolOf(String protocolName) {
        return switch (protocolName) {
            case "PLAY" -> Protocol.PLAY;
            case "CONFIGURATION" -> Protocol.CONFIGURATION;
            default -> throw new IllegalArgumentException("Unsupported packet protocol: " + protocolName);
        };
    }

    /** Selects tracking recipients for entity packets, excluding or including the entity itself as requested. */
    public static <T> List<T> trackingRecipients(Collection<T> trackers, T entity, boolean includeSelf) {
        Set<T> out = new LinkedHashSet<>();
        for (T player : trackers) {
            if (player == null) continue;
            if (!includeSelf && player == entity) continue;
            out.add(player);
        }
        if (includeSelf && entity != null) out.add(entity);
        return new ArrayList<>(out);
    }

    public static boolean shouldWarnUnwired(String id) {
        return WARNED_UNWIRED.add(id);
    }

    public static boolean shouldLogReceive(String id, String side) {
        return LOGGED_RECV.add(side + ":" + id);
    }

    public static boolean shouldLogSend(String id, String side) {
        return LOGGED_SEND.add(side + ":" + id);
    }

    public static void clear() {
        PLAY.clear();
        CONFIGURATION.clear();
        WARNED_UNWIRED.clear();
        LOGGED_RECV.clear();
        LOGGED_SEND.clear();
    }

    /** Hooks into fabric-26's NeoPayloadFabric when present. */
    static void registerServer() {
        invokeBridge("registerServer");
    }

    /** Hooks into fabric-26's NeoPayloadFabric when present. */
    static void registerClient() {
        invokeBridge("registerClient");
    }

    private static void invokeBridge(String method) {
        try {
            Class.forName("dev.universalcraft.neo.NeoPayloadFabric").getMethod(method).invoke(null);
        } catch (ClassNotFoundException ignored) {
            // Game version without the NeoForge payload bridge.
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new IllegalStateException("Failed to initialize NeoForge payload networking (" + method + ")", cause);
        }
    }

    private static Map<String, Entry> map(Protocol protocol) {
        return protocol == Protocol.PLAY ? PLAY : CONFIGURATION;
    }
}
