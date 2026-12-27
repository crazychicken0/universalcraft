package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Arrays;
import java.util.Optional;

/** The game's player predicate for a list of conditions (26.4): one condition holder. */
final class T20Players {
    private T20Players() {
    }

    /** 1.20.1's loot condition JSON in 26.4's shape (tinkers21: the translation data files get). */
    static JsonElement upgrade(JsonElement json) {
        return dev.universalcraft.core.T21Data.translate("loot_table", json, "1.20.1", "26.4");
    }

    @SuppressWarnings("rawtypes")
    static Optional wrap(LootItemCondition[] conditions) {
        LootItemCondition all = conditions.length == 1 ? conditions[0]
                : AllOfCondition.allOf(HolderSet.direct(Arrays.stream(conditions).map(c -> Holder.direct(c)).toList()));
        return Optional.of(Holder.direct(all));
    }
}
