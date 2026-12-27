package dev.universalcraft.forge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Forge's loot condition forge:loot_table_id for 26.4, where the condition type registry holds the codec itself:
 * passes when the table being rolled is the one named in "loot_table_id" (the queried table, see ForgeLoot). It uses no
 * context parameters and is never constant, as in Forge.
 */
public record ForgeLootCondition(Identifier targetLootTableId) implements LootItemCondition {
    public static final MapCodec<ForgeLootCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.fieldOf("loot_table_id").forGetter(ForgeLootCondition::targetLootTableId)).apply(i, ForgeLootCondition::new));

    public static void register() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Identifier.fromNamespaceAndPath("forge", "loot_table_id"), CODEC);
    }

    @Override
    public MapCodec<? extends LootItemCondition> codec() {
        return CODEC;
    }

    @Override
    public void validate(ValidationContext context) {
    }

    @Override
    public Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context) {
        return null;
    }

    @Override
    public boolean test(LootContext context) {
        return ForgeLoot.queriedId(context).equals(targetLootTableId);
    }
}
