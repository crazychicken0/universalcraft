package dev.universalcraft.join;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwarePreparedRecipe;
import net.fabricmc.fabric.mixin.recipe.sync.RecipeManagerAccessor;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Has a server send its recipes to the players, as servers did when the converted mods were written: their screens and
 * blocks read recipes on the client. Only when there are mods that both sides have.
 */
public final class RecipeSharing implements ModInitializer {
    @Override
    public void onInitialize() {
        // a UniversalCraft installed as a Fabric mod names no shared mods: it says it can take the recipes in any case
        if (System.getProperty("uc.version") != null && System.getProperty("uc.sharedJars", "").isEmpty()) {
            return;
        }
        for (RecipeSerializer<?> serializer : BuiltInRegistries.RECIPE_SERIALIZER) {
            RecipeSynchronization.synchronizeRecipeSerializer(serializer);
        }
        // mods that start after this one
        RegistryEntryAddedCallback.event(BuiltInRegistries.RECIPE_SERIALIZER)
                .register((rawId, id, serializer) -> RecipeSynchronization.synchronizeRecipeSerializer(serializer));
        // Fabric sends the recipes from this event, when a player joins and when data packs are reloaded, in a phase
        // after the default one. This one is ahead of both.
        Identifier first = Identifier.fromNamespaceAndPath("universalcraft", "recipes");
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(first,
                (player, joined) -> leaveOutWhatCannotBeSent(player.level().getServer()));
    }

    /** The recipes that were last tried: a reload or a late reading of recipes makes new ones. */
    private static WeakReference<Object> tried = new WeakReference<>(null);

    /**
     * A recipe that cannot be written for the network, or not read back, would end the connection of everyone who joins.
     * Each recipe is tried once, and those that fail are kept back and named: a mod's screen does not show them, but the
     * player can play.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void leaveOutWhatCannotBeSent(MinecraftServer server) {
        Object map = ((RecipeManagerAccessor) server.getRecipeManager()).getRecipes();
        if (tried.get() == map) {
            return;
        }
        tried = new WeakReference<>(map);
        SyncedSerializerAwarePreparedRecipe recipes = (SyncedSerializerAwarePreparedRecipe) map;
        for (RecipeSerializer<?> serializer : BuiltInRegistries.RECIPE_SERIALIZER) {
            List<RecipeHolder<?>> of = (List) recipes.fabric_getRecipesBySyncedSerializer((RecipeSerializer) serializer);
            if (of == null) continue;
            StreamCodec codec = serializer.streamCodec();
            of.removeIf(recipe -> !canBeSent(server, codec, recipe));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean canBeSent(MinecraftServer server, StreamCodec codec, RecipeHolder<?> recipe) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            codec.encode(buf, recipe.value());
            codec.decode(buf);
            if (buf.isReadable()) throw new IllegalStateException(buf.readableBytes() + " bytes were left over");
            return true;
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("universalcraft").warn("The recipe {} is not sent to players: {}",
                    recipe.id().identifier(), e.toString());
            return false;
        } finally {
            buf.release();
        }
    }
}
