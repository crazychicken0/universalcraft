package dev.universalcraft.core;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.shim.T6Loot;
import dev.universalcraft.shim.T6LootSerializer;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers6's loot serializer codec, its Forge hooks and events (without a running game: no entities, no reload). */
class Tinkers6Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // As once mod loading is complete; before that Forge's bus drops events.
        MinecraftForge.EVENT_BUS.start();
    }

    /** A 1.20.1-style condition with a Gson serializer, as a converted mod has. */
    record Level(int min) implements LootItemCondition {
        static LootItemConditionType type;

        @Override
        public LootItemConditionType getType() {
            return type;
        }

        @Override
        public boolean test(LootContext context) {
            return true;
        }
    }

    static final class LevelSerializer implements T6LootSerializer<Level> {
        @Override
        public void method_516(JsonObject json, Level value, JsonSerializationContext context) {
            json.addProperty("min", value.min());
        }

        @Override
        public Level method_517(JsonObject json, JsonDeserializationContext context) {
            return new Level(json.get("min").getAsInt());
        }
    }

    @Test
    void lootSerializerReadsAndWritesThroughItsCodec() {
        Level.type = T6Loot.conditionType(new LevelSerializer());
        @SuppressWarnings("unchecked")
        Codec<LootItemCondition> codec = (Codec<LootItemCondition>) (Codec<?>) Level.type.codec().codec();
        JsonElement json = JsonParser.parseString("{\"min\": 3}");
        LootItemCondition read = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(new Level(3), read);
        JsonElement written = codec.encodeStart(JsonOps.INSTANCE, new Level(7)).getOrThrow();
        assertEquals(7, written.getAsJsonObject().get("min").getAsInt());
        // A failing serializer is a codec error, not an exception.
        assertTrue(codec.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).error().isPresent());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void composeRunsFunctionsInOrder() {
        BiFunction<ItemStack, LootContext, ItemStack> one = (s, c) -> s.copyWithCount(s.getCount() + 1);
        BiFunction<ItemStack, LootContext, ItemStack> twice = (s, c) -> s.copyWithCount(s.getCount() * 2);
        BiFunction all = T6Loot.compose(new BiFunction[] {one, twice});
        assertEquals(4, ((ItemStack) all.apply(new ItemStack(Items.STICK), null)).getCount());
    }

    @Test
    void criticalHitResults() {
        // DEFAULT keeps the game's choice, ALLOW forces a critical hit, DENY none.
        assertTrue(ForgeHooks.getCriticalHit(null, null, true, 1.5F) != null);
        assertNull(ForgeHooks.getCriticalHit(null, null, false, 1.0F));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, CriticalHitEvent.class, e -> {
            if (e.getOldDamageModifier() == 1.0F) {
                e.setResult(Event.Result.ALLOW);
                e.setDamageModifier(2.0F);
            } else if (e.getOldDamageModifier() == 1.25F) {
                e.setResult(Event.Result.DENY);
            }
        });
        CriticalHitEvent forced = ForgeHooks.getCriticalHit(null, null, false, 1.0F);
        assertEquals(2.0F, forced.getDamageModifier());
        assertFalse(forced.isVanillaCritical());
        assertNull(ForgeHooks.getCriticalHit(null, null, true, 1.25F));
    }

    @Test
    void livingFallCancelAndChange() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingFallEvent.class, e -> {
            if (e.getDistance() > 100) e.setCanceled(true);
            else e.setDamageMultiplier(0.5F);
        });
        assertNull(ForgeHooks.onLivingFall(null, 200, 1));
        float[] fall = ForgeHooks.onLivingFall(null, 10, 1);
        assertEquals(10, fall[0]);
        assertEquals(0.5F, fall[1]);
    }

    @Test
    void craftingPlayerIsClearable() {
        assertNull(ForgeHooks.getCraftingPlayer());
        ForgeHooks.setCraftingPlayer(null);
        assertNull(ForgeHooks.getCraftingPlayer());
    }

    @Test
    void tagsUpdatedStaticDataOnlyOncePerGame() {
        assertTrue(new TagsUpdatedEvent(null, false, false).shouldUpdateStaticData());
        assertEquals(TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD, new TagsUpdatedEvent(null, false, false).getUpdateCause());
        assertTrue(new TagsUpdatedEvent(null, true, false).shouldUpdateStaticData());
        assertFalse(new TagsUpdatedEvent(null, true, true).shouldUpdateStaticData());
    }

    @Test
    void reloadListenersKeepTheirOrder() {
        AddReloadListenerEvent event = new AddReloadListenerEvent(null, null, null);
        net.minecraft.server.packs.resources.PreparableReloadListener a = (net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> { };
        net.minecraft.server.packs.resources.PreparableReloadListener b = (net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> { };
        event.addListener(a);
        event.addListener(b);
        assertSame(a, event.getListeners().get(0));
        assertSame(b, event.getListeners().get(1));
    }
}
