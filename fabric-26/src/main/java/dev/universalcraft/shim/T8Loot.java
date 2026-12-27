package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.forge.ForgeLoot;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * tinkers8's loot shims for 26.4 (rules in tinkers8.rules), the same as the main copy; this one is compiled with the
 * 26.4 access widener, which opens ApplyBonusCount.FORMULAS as the main one does for 1.21.10.
 */
public final class T8Loot {
    private T8Loot() { }

    /** Forge's LootTable.getLootTableId(): the id it was loaded under, or null for a table made in code. */
    public static Identifier tableId(LootTable table) {
        return ForgeLoot.tableId(table);
    }

    /** Forge's LootTable.getPool(name). */
    public static LootPool getPool(LootTable table, String name) {
        return ForgeLoot.pool(table, name);
    }

    private static final java.util.Map<LootPool, LootPoolEntryContainer[]> ENTRY_ARRAYS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** LootPool.entries, an array in 1.20.1 and a list now. */
    public static LootPoolEntryContainer[] poolEntries(LootPool pool) {
        // An array a mod put there stays the pool's own, so that what it writes into it afterwards counts.
        LootPoolEntryContainer[] written = ENTRY_ARRAYS.get(pool);
        if (written != null && java.util.Arrays.asList(written).equals(((ForgeLoot.Pool) pool).universalcraft$entries())) return written;
        return ((ForgeLoot.Pool) pool).universalcraft$entries().toArray(new LootPoolEntryContainer[0]);
    }

    /** Writing LootPool.entries, which TConstruct's and Forge mods' access transformers made writable. */
    public static void setPoolEntries(LootPool pool, LootPoolEntryContainer[] entries) {
        ENTRY_ARRAYS.put(pool, entries);
        ((ForgeLoot.Pool) pool).universalcraft$setEntries(java.util.Arrays.asList(entries));
    }

    /** MinecraftServer.getLootData(): the loot tables, predicates and modifiers are reloadable registries now. */
    public static T8LootData lootData(MinecraftServer server) {
        return new T8LootData(server);
    }

    /** LootDataType.directory(): the data folder of that kind, today's name ("loot_table" where 1.20.1 had "loot_tables"). */
    public static String lootDirectory(LootDataType<?> type) {
        return Registries.elementsDirPath(type.registryKey());
    }

    /** ApplyBonusCount.FORMULAS: 1.20.1's readers of a formula's parameters, by formula id, from today's formula types. */
    public static Map<Identifier, T8FormulaDeserializer> formulas() {
        Map<Identifier, T8FormulaDeserializer> out = new HashMap<>();
        for (Map.Entry<Identifier, ApplyBonusCount.FormulaType> e : ApplyBonusCount.FORMULAS.entrySet()) {
            Codec<? extends ApplyBonusCount.Formula> codec = e.getValue().codec();
            out.put(e.getKey(), (json, context) -> codec.parse(JsonOps.INSTANCE, json).getOrThrow(JsonParseException::new));
        }
        return out;
    }

    /** Formula.getType(), the formula's id in 1.20.1. */
    public static Identifier formulaId(ApplyBonusCount.Formula formula) {
        return formula.getType().id();
    }

    /** Formula.serializeParams(json, context): the formula's parameters, written by its codec into json. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void formulaParams(ApplyBonusCount.Formula formula, JsonObject json, JsonSerializationContext context) {
        Codec codec = formula.getType().codec();
        com.mojang.serialization.DataResult<JsonElement> result = codec.encodeStart(JsonOps.INSTANCE, formula);
        JsonElement params = result.getOrThrow(JsonParseException::new);
        if (params instanceof JsonObject o) o.entrySet().forEach(e -> json.add(e.getKey(), e.getValue()));
    }
}
