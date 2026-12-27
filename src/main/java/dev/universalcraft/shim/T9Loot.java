package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.forge.T9LootFrom;
import dev.universalcraft.forge.T9Looting;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;
import java.util.function.Supplier;

/** tinkers9's loot shims (rules in tinkers9.rules). */
public final class T9Loot {
    private T9Loot() { }

    /** Forge's LootContext.getLootingModifier(): the killer's Looting after LootingLevelEvent. */
    public static int lootingModifier(LootContext context) {
        return T9Looting.modifier(context);
    }

    /** Forge's BlockBehaviour.Properties.lootFrom(block): drop what the supplied block drops (mixin9.T9LootFromBlockMixin). */
    public static BlockBehaviour.Properties lootFrom(BlockBehaviour.Properties properties, Supplier<? extends Block> block) {
        ((T9LootFrom) properties).universalcraft$setLootFrom(block);
        return properties;
    }

    private static final StatePropertiesPredicate ANY = new StatePropertiesPredicate(List.of());

    /** StatePropertiesPredicate.ANY of 1.20.1: no property to match, so every state matches. */
    public static StatePropertiesPredicate anyState() {
        return ANY;
    }

    private static boolean isAny(StatePropertiesPredicate p) {
        return p == null || p.properties().isEmpty();
    }

    /** StatePropertiesPredicate.fromJson: null or JSON null is ANY, else today's codec reads the same object. */
    public static StatePropertiesPredicate stateFromJson(JsonElement json) {
        if (json == null || json.isJsonNull()) return ANY;
        return StatePropertiesPredicate.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(com.google.gson.JsonParseException::new);
    }

    /** StatePropertiesPredicate.serializeToJson(): ANY is JSON null, else the same object today's codec writes. */
    public static JsonElement stateToJson(StatePropertiesPredicate predicate) {
        if (isAny(predicate)) return JsonNull.INSTANCE;
        return StatePropertiesPredicate.CODEC.encodeStart(JsonOps.INSTANCE, predicate).getOrThrow(IllegalStateException::new);
    }

    /** StatePropertiesPredicate.Builder.build(): a builder with no properties gave ANY. */
    public static StatePropertiesPredicate buildState(StatePropertiesPredicate.Builder builder) {
        return builder.build().orElse(ANY);
    }
}