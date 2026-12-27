package dev.universalcraft.forge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifierManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.LootTableLoadEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.List;
import java.util.Optional;

/**
 * Forge's loot additions (tinkers8):
 * <ul>
 * <li>Global loot modifiers: the registry forge:global_loot_modifier_serializers of their codecs, the
 * LootModifierManager added to each server data load (as Forge's own mod did), and ForgeHooks.modifyLoot run where
 * Forge's LootTable ran it: when a table is rolled into a list, filled into a container or rolled by the game for drops
 * (T8LootTableMixin), not for tables nested in other tables.</li>
 * <li>Loot table ids (LootTable.getLootTableId) and the queried table id of a loot context, which loot_table_id
 * conditions test.</li>
 * <li>LootTableLoadEvent for each table of the game's and mods' data, from Fabric API's loot table replacement event;
 * Forge did not post it for tables from a world's data packs ("custom" tables) and does not here either.</li>
 * <li>Pool names (LootTable.getPool): Forge read a pool's "name" or named unnamed pools "main", "pool1", ... in order;
 * the game no longer reads names, so they are read again from the table's file while it loads.</li>
 * </ul>
 */
public final class ForgeLoot {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    public static final ResourceKey<Registry<Codec<? extends IGlobalLootModifier>>> KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "global_loot_modifier_serializers"));
    /** Forge's LootTableIdCondition.UNKNOWN_LOOT_TABLE. */
    public static final ResourceLocation UNKNOWN_LOOT_TABLE = ResourceLocation.fromNamespaceAndPath("forge", "unknown_loot_table");

    private static MappedRegistry<Codec<? extends IGlobalLootModifier>> registry;
    private static volatile LootModifierManager manager;
    private static volatile RegistryAccess loading;
    private static volatile net.minecraft.core.HolderLookup.Provider tags;
    private static volatile ResourceManager resources;

    private ForgeLoot() { }

    /** LootTable's table id and its pools (T8LootTableMixin). */
    public interface Table {
        @Nullable ResourceLocation universalcraft$id();

        void universalcraft$setId(ResourceLocation id);

        List<LootPool> universalcraft$pools();
    }

    /** LootContext's queried table id (T8LootContextMixin). */
    public interface Context {
        @Nullable ResourceLocation universalcraft$queriedId();

        void universalcraft$setQueriedId(ResourceLocation id);
    }

    /** LootPool's name and entries (T8LootPoolMixin). */
    public interface Pool {
        @Nullable String universalcraft$name();

        void universalcraft$setName(String name);

        List<LootPoolEntryContainer> universalcraft$entries();

        void universalcraft$setEntries(List<LootPoolEntryContainer> entries);
    }

    /** The registry of loot modifier codecs; made, and listed among the game's registries while they are open, on first use. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized Registry<Codec<? extends IGlobalLootModifier>> registry() {
        if (registry != null) return registry;
        // Listed among the game's registries with its first codec: no mod may have one, and the game reports every
        // listed registry that stays empty as an error.
        registry = new MappedRegistry<>(KEY, Lifecycle.stable()) {
            private boolean listed;

            @Override
            public net.minecraft.core.Holder.Reference<Codec<? extends IGlobalLootModifier>> register(
                    ResourceKey<Codec<? extends IGlobalLootModifier>> key, Codec<? extends IGlobalLootModifier> codec,
                    net.minecraft.core.RegistrationInfo info) {
                var holder = super.register(key, codec, info);
                if (!listed) {
                    listed = true;
                    try {
                        Registry.register((Registry) BuiltInRegistries.REGISTRY, KEY.location(), this);
                    } catch (IllegalStateException frozen) {
                        // Without Fabric API the game's registries close before mods start; the codec is still found here.
                    }
                }
                return holder;
            }
        };
        return registry;
    }

    /** Called once at start (Tinkers8Bootstrap): the modifier loader joins every data load. */
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, AddReloadListenerEvent.class, e -> {
            loading = e.getRegistryAccess();
            LootModifierManager m = new LootModifierManager();
            manager = m;
            e.addListener(m);
        });
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("fabric-loot-api-v3")) Events.register();
    }

    /** The ops of the data being loaded, with its registries when known. */
    public static <T> DynamicOps<T> loadingOps(DynamicOps<T> ops) {
        net.minecraft.core.HolderLookup.Provider pending = tags;
        if (pending != null) return pending.createSerializationContext(ops);
        RegistryAccess access = loading;
        return access == null ? ops : access.createSerializationContext(ops);
    }

    /** The lookup of the data being loaded that knows its tags, which are bound only later (ForgeReloadMixin). */
    public static void loadingLookup(net.minecraft.core.HolderLookup.Provider lookup) {
        tags = lookup;
    }

    /** The resources of the data being loaded (T8ReloadRegistriesMixin, at the start of loading the loot tables). */
    public static void loadingResources(ResourceManager manager) {
        resources = manager;
    }

    /** ForgeHooks.modifyLoot: the queried table id is set if not yet, then every modifier in turn. */
    public static ObjectArrayList<ItemStack> modifyLoot(@Nullable ResourceLocation lootTableId, ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        setQueriedId(context, lootTableId);
        LootModifierManager m = manager;
        if (m == null) return generatedLoot;
        for (IGlobalLootModifier mod : m.getAllLootMods()) generatedLoot = mod.apply(generatedLoot, context);
        return generatedLoot;
    }

    /** Whether any loot modifiers are loaded; without them tables roll as the game rolls them. */
    public static boolean active() {
        LootModifierManager m = manager;
        return m != null && !m.getAllLootMods().isEmpty();
    }

    /** What T8LootTableMixin runs on a table's rolled list: the modifiers, when any are loaded. */
    public static ObjectArrayList<ItemStack> modify(LootTable table, ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!active()) return loot;
        return modifyLoot(tableId(table), loot, context);
    }

    @Nullable
    public static ResourceLocation tableId(LootTable table) {
        return ((Table) table).universalcraft$id();
    }

    public static ResourceLocation queriedId(LootContext context) {
        ResourceLocation id = ((Context) context).universalcraft$queriedId();
        return id == null ? UNKNOWN_LOOT_TABLE : id;
    }

    /** Forge's LootContext.setQueriedLootTableId: only the first id given sticks. */
    public static void setQueriedId(LootContext context, @Nullable ResourceLocation id) {
        Context c = (Context) context;
        if (c.universalcraft$queriedId() == null) c.universalcraft$setQueriedId(id);
    }

    /** Forge's LootTable.getPool(name): the first pool of that name, or null. */
    @Nullable
    public static LootPool pool(LootTable table, String name) {
        for (LootPool p : ((Table) table).universalcraft$pools()) if (name.equals(((Pool) p).universalcraft$name())) return p;
        return null;
    }

    /** A table loaded from the game's or a mod's data, or from a world's data pack ("custom"); the table to keep. */
    static LootTable loaded(ResourceLocation id, LootTable table, boolean custom) {
        ((Table) table).universalcraft$setId(id);
        if (custom) {
            for (LootPool p : ((Table) table).universalcraft$pools()) ((Pool) p).universalcraft$setName("custom#" + System.identityHashCode(p));
            return table;
        }
        namePools(id, table);
        LootTableLoadEvent event = new LootTableLoadEvent(id, table);
        LootTable out = MinecraftForge.EVENT_BUS.post(event) ? LootTable.EMPTY : event.getTable();
        if (out != table && out != null && out != LootTable.EMPTY) {
            ((Table) out).universalcraft$setId(id);
        }
        return out == null ? table : out;
    }

    private static void namePools(ResourceLocation id, LootTable table) {
        List<LootPool> pools = ((Table) table).universalcraft$pools();
        JsonArray named = poolsJson(id);
        int count = 0;
        for (int i = 0; i < pools.size(); i++) {
            JsonElement json = named != null && i < named.size() ? named.get(i) : null;
            String name;
            if (json != null && json.isJsonObject() && json.getAsJsonObject().has("name")) name = json.getAsJsonObject().get("name").getAsString();
            else name = ++count == 1 ? "main" : "pool" + (count - 1);
            ((Pool) pools.get(i)).universalcraft$setName(name);
        }
    }

    /** The "pools" of the table's file, as the game read it (the top data pack's copy). */
    @Nullable
    private static JsonArray poolsJson(ResourceLocation id) {
        ResourceManager rm = resources;
        if (rm == null) return null;
        ResourceLocation file = FileToIdConverter.registry(Registries.LOOT_TABLE).idToFile(id);
        Optional<Resource> resource = rm.getResource(file);
        if (resource.isEmpty()) return null;
        try (Reader reader = resource.get().openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            if (json.isJsonObject() && json.getAsJsonObject().get("pools") instanceof JsonArray a) return a;
        } catch (Exception e) {
            LOG.debug("Could not read the pool names of loot table {}", id, e);
        }
        return null;
    }

    /** After loading: the ids of the tables as they are kept (Fabric API rebuilds tables after its own events). */
    static void allLoaded(Registry<LootTable> tables) {
        tables.entrySet().forEach(e -> ((Table) e.getValue()).universalcraft$setId(e.getKey().location()));
        resources = null;
    }

    /** Fabric API's loot events; only loaded when Fabric API's loot module is there. */
    static final class Events {
        static void register() {
            net.fabricmc.fabric.api.loot.v3.LootTableEvents.REPLACE.register((key, original, source, registries) -> {
                LootTable kept = loaded(key.location(), original, source == net.fabricmc.fabric.api.loot.v3.LootTableSource.DATA_PACK);
                return kept == original ? null : kept;
            });
            net.fabricmc.fabric.api.loot.v3.LootTableEvents.ALL_LOADED.register((rm, tables) -> allLoaded(tables));
        }
    }
}
