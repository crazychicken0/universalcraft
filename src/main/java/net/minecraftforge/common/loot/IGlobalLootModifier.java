package net.minecraftforge.common.loot;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.forge.ForgeLoot;
import dev.universalcraft.shim.T6LootGame;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * Forge's global loot modifier: changes the drops of every loot table rolled (ForgeLoot, from LootTable's own rolls as
 * Forge did). Modifiers are read from data/&lt;ns&gt;/loot_modifiers by LootModifierManager; their codecs are registered in
 * forge:global_loot_modifier_serializers and chosen by the "type" key.
 */
public interface IGlobalLootModifier {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Codec<IGlobalLootModifier> DIRECT_CODEC = Codec.lazyInitialized(() -> (Codec) ForgeLoot.registry().byNameCodec())
            .dispatch(m -> (Codec<IGlobalLootModifier>) ((IGlobalLootModifier) m).codec(), c -> MapCodec.assumeMapUnsafe((Codec<IGlobalLootModifier>) c));

    /**
     * The "conditions" array. Forge read it with its loot Gson; the game reads loot with codecs now, and the conditions
     * of 1.20.1 mods are registered as codec types (tinkers6), so the game's condition codec reads every one of them.
     */
    @SuppressWarnings("unchecked")
    Codec<LootItemCondition[]> LOOT_CONDITIONS_CODEC = ((Codec<LootItemCondition>) T6LootGame.codecFor(LootItemCondition.class)).listOf()
            .xmap(list -> list.toArray(new LootItemCondition[0]), array -> List.of(array));

    /** A dynamic's value as JSON. */
    @SuppressWarnings("unchecked")
    static <U> JsonElement getJson(Dynamic<?> dynamic) {
        Dynamic<U> typed = (Dynamic<U>) dynamic;
        return typed.getValue() instanceof JsonElement json ? json : typed.getOps().convertTo(JsonOps.INSTANCE, typed.getValue());
    }

    ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context);

    Codec<? extends IGlobalLootModifier> codec();
}
