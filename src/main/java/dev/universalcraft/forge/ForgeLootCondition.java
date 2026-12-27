package dev.universalcraft.forge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Forge's loot condition forge:loot_table_id: passes when the table being rolled is the one named in "loot_table_id"
 * (the queried table, see ForgeLoot). This copy is for 1.21.10; fabric-26 has its own.
 */
public record ForgeLootCondition(ResourceLocation targetLootTableId) implements LootItemCondition {
    public static final MapCodec<ForgeLootCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("loot_table_id").forGetter(ForgeLootCondition::targetLootTableId)).apply(i, ForgeLootCondition::new));
    private static LootItemConditionType type;

    public static void register() {
        type = Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "loot_table_id"),
                new LootItemConditionType(CODEC));
    }

    @Override
    public LootItemConditionType getType() {
        return type;
    }

    @Override
    public boolean test(LootContext context) {
        return ForgeLoot.queriedId(context).equals(targetLootTableId);
    }
}
