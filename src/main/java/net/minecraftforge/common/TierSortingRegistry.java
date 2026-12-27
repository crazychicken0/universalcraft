// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.universalcraft.shim.OldTier;
import dev.universalcraft.shim.OldTiers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Forge's TierSortingRegistry: tiers in order of strength, so that a tier can mine every block its weaker tiers can.
 * Vanilla's tiers come first (wood, gold, stone, iron, diamond, netherite), and mods slot theirs in between with
 * before/after constraints. The order is worked out again whenever the server loads its data, unless a data pack
 * gives one in forge:item_tier_ordering.json, and is sent to each player as they join, as Forge does.
 */
public class TierSortingRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("TierSortingRegistry");
    private static final ResourceLocation ITEM_TIER_ORDERING_JSON = ResourceLocation.fromNamespaceAndPath("forge", "item_tier_ordering.json");
    private static final String PROTOCOL_VERSION = "1.0";

    private static boolean hasCustomTiers = false;
    private static final BiMap<ResourceLocation, OldTier> tiers = HashBiMap.create();
    private static final Multimap<ResourceLocation, ResourceLocation> edges = HashMultimap.create();
    private static final Multimap<ResourceLocation, ResourceLocation> vanillaEdges = HashMultimap.create();
    private static final List<OldTier> sortedTiers = new ArrayList<>();
    private static final List<OldTier> sortedTiersUnmodifiable = Collections.unmodifiableList(sortedTiers);
    private static SimpleChannel channel;

    static {
        ResourceLocation wood = ResourceLocation.withDefaultNamespace("wood");
        ResourceLocation stone = ResourceLocation.withDefaultNamespace("stone");
        ResourceLocation iron = ResourceLocation.withDefaultNamespace("iron");
        ResourceLocation diamond = ResourceLocation.withDefaultNamespace("diamond");
        ResourceLocation netherite = ResourceLocation.withDefaultNamespace("netherite");
        ResourceLocation gold = ResourceLocation.withDefaultNamespace("gold");
        processTier(OldTiers.WOOD, wood, List.of(), List.of());
        processTier(OldTiers.GOLD, gold, List.of(wood), List.of(stone));
        processTier(OldTiers.STONE, stone, List.of(wood), List.of(iron));
        processTier(OldTiers.IRON, iron, List.of(stone), List.of(diamond));
        processTier(OldTiers.DIAMOND, diamond, List.of(iron), List.of(netherite));
        processTier(OldTiers.NETHERITE, netherite, List.of(diamond), List.of());
        vanillaEdges.putAll(edges);
    }

    public TierSortingRegistry() { }

    /**
     * Registers a tier. {@code after} and {@code before} hold tiers, their names, or name strings.
     * @throws IllegalStateException if the name is taken
     */
    public static synchronized OldTier registerTier(OldTier tier, ResourceLocation name, List<Object> after, List<Object> before) {
        if (tiers.containsKey(name)) throw new IllegalStateException("Duplicate tier name " + name);
        processTier(tier, name, after, before);
        hasCustomTiers = true;
        return tier;
    }

    /** The tiers in order, weakest first; empty until the server has loaded its data. */
    public static List<OldTier> getSortedTiers() {
        return sortedTiersUnmodifiable;
    }

    @Nullable
    public static OldTier byName(ResourceLocation name) {
        return tiers.get(name);
    }

    @Nullable
    public static ResourceLocation getName(OldTier tier) {
        return tiers.inverse().get(tier);
    }

    public static boolean isTierSorted(OldTier tier) {
        return getName(tier) != null;
    }

    /** Whether the tier can mine the block: no stronger tier claims it with its tag (vanilla levels if unsorted). */
    public static boolean isCorrectTierForDrops(OldTier tier, BlockState state) {
        if (!isTierSorted(tier)) return isCorrectTierVanilla(tier, state);
        for (int x = sortedTiers.indexOf(tier) + 1; x < sortedTiers.size(); x++) {
            TagKey<Block> tag = sortedTiers.get(x).getTag();
            if (tag != null && state.is(tag)) return false;
        }
        return true;
    }

    public static List<OldTier> getTiersLowerThan(OldTier tier) {
        if (!isTierSorted(tier)) return List.of();
        return sortedTiers.stream().takeWhile(t -> t != tier).toList();
    }

    private static boolean isCorrectTierVanilla(OldTier tier, BlockState state) {
        int level = tier.universalcraft$level();
        if (level < 3 && state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return false;
        if (level < 2 && state.is(BlockTags.NEEDS_IRON_TOOL)) return false;
        return level >= 1 || !state.is(BlockTags.NEEDS_STONE_TOOL);
    }

    private static void processTier(OldTier tier, ResourceLocation name, List<Object> afters, List<Object> befores) {
        tiers.put(name, tier);
        for (Object after : afters) edges.put(getTierName(after), name);
        for (Object before : befores) edges.put(name, getTierName(before));
    }

    private static ResourceLocation getTierName(Object entry) {
        if (entry instanceof String s) return ResourceLocation.parse(s);
        if (entry instanceof ResourceLocation rl) return rl;
        if (entry instanceof OldTier t) return Objects.requireNonNull(getName(t), "Can't have sorting dependencies for tiers not registered in the TierSortingRegistry");
        throw new IllegalStateException("Invalid object type passed into the tier dependencies " + entry.getClass());
    }

    static boolean allowVanilla() {
        return !hasCustomTiers;
    }

    /** Called once by UniversalCraft's Forge layer at start, where Forge's own mod calls it. */
    public static void init() {
        channel = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("forge", "tier_sorting"), () -> PROTOCOL_VERSION,
                NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION), NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION));
        channel.registerMessage(0, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, TierSortingRegistry::handle,
                Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false,
                PlayerEvent.PlayerLoggedInEvent.class, TierSortingRegistry::playerLoggedIn);
    }

    /** What Forge's reload listener does once the server's data is loaded: the data pack's order, or a sort. */
    public static void reload(MinecraftServer server, ResourceManager resources) {
        JsonObject data = new JsonObject();
        Optional<Resource> found = resources.getResource(ITEM_TIER_ORDERING_JSON);
        if (found.isPresent()) {
            try (Reader reader = found.get().openAsReader()) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed instanceof JsonObject o) data = o;
            } catch (Exception e) {
                LOGGER.error("Could not read Tier sorting file " + ITEM_TIER_ORDERING_JSON, e);
            }
        }
        try {
            if (data.size() > 0) {
                List<OldTier> customOrder = new ArrayList<>();
                for (JsonElement entry : data.getAsJsonArray("order")) {
                    ResourceLocation id = ResourceLocation.parse(entry.getAsString());
                    OldTier tier = byName(id);
                    if (tier == null) throw new IllegalStateException("Tier not found with name " + id);
                    customOrder.add(tier);
                }
                List<OldTier> missing = tiers.values().stream().filter(t -> !customOrder.contains(t)).toList();
                if (!missing.isEmpty()) {
                    throw new IllegalStateException("Tiers missing from the ordered list: " + String.join(", ",
                            missing.stream().map(t -> Objects.toString(getName(t))).toList()));
                }
                setTierOrder(server, customOrder);
                return;
            }
        } catch (Exception e) {
            LOGGER.error("Error parsing Tier sorting file " + ITEM_TIER_ORDERING_JSON, e);
        }
        setTierOrder(server, sorted());
    }

    /** Forge's sort: a topological sort of the constraint graph, ties broken by the order tiers were registered in. */
    static List<OldTier> sorted() {
        // HashBiMap iterates in insertion order, which is the node order of Forge's graph.
        List<OldTier> nodes = new ArrayList<>(tiers.values());
        Map<OldTier, Set<OldTier>> out = new HashMap<>();
        Map<OldTier, Integer> in = new HashMap<>();
        for (OldTier t : nodes) {
            out.put(t, new LinkedHashSet<>());
            in.put(t, 0);
        }
        edges.forEach((from, to) -> {
            OldTier a = tiers.get(from), b = tiers.get(to);
            if (a != null && b != null && out.get(a).add(b)) in.merge(b, 1, Integer::sum);
        });
        Deque<OldTier> ready = new ArrayDeque<>();
        for (OldTier t : nodes) if (in.get(t) == 0) ready.add(t);
        List<OldTier> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            OldTier t = ready.poll();
            order.add(t);
            for (OldTier next : out.get(t)) if (in.merge(next, -1, Integer::sum) == 0) ready.add(next);
        }
        if (order.size() != nodes.size()) throw new IllegalStateException("Tier sorting constraints form a cycle");
        return order;
    }


    private static void setTierOrder(@Nullable MinecraftServer server, List<OldTier> order) {
        Runnable apply = () -> {
            sortedTiers.clear();
            sortedTiers.addAll(order);
            if (server != null && channel != null) channel.send(PacketDistributor.ALL.noArg(), new SyncPacket(names()));
        };
        if (server != null) server.execute(apply);
        else apply.run();
    }

    private static List<ResourceLocation> names() {
        return sortedTiers.stream().map(TierSortingRegistry::getName).toList();
    }

    private static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (channel != null && event.getEntity() instanceof ServerPlayer player) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), new SyncPacket(names()));
        }
    }

    private static void handle(SyncPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            sortedTiers.clear();
            for (ResourceLocation id : packet.tiers) {
                OldTier tier = byName(id);
                if (tier != null) sortedTiers.add(tier);
            }
        });
        context.get().setPacketHandled(true);
    }

    private record SyncPacket(List<ResourceLocation> tiers) {
        void encode(FriendlyByteBuf buf) {
            // Written by hand, as writeCollection does: 26.4 dropped that method.
            buf.writeVarInt(tiers.size());
            for (ResourceLocation id : tiers) buf.writeUtf(id.toString());
        }

        static SyncPacket decode(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<ResourceLocation> tiers = new ArrayList<>(n);
            for (int i = 0; i < n; i++) tiers.add(ResourceLocation.parse(buf.readUtf()));
            return new SyncPacket(tiers);
        }
    }
}
