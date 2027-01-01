package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Advancements as mods made before 1.20.2 used them (tinkers14.rules): an Advancement knew its id, and the server's
 * advancement manager listed Advancements. Since 1.20.2 the id is on the AdvancementHolder that wraps it.
 */
public final class T14Advancements {
    private T14Advancements() { }

    /** ServerAdvancementManager.getAllAdvancements: the advancements themselves, in the manager's order. */
    public static Collection<Advancement> all(ServerAdvancementManager manager) {
        List<Advancement> out = new ArrayList<>();
        for (AdvancementHolder h : manager.getAllAdvancements()) out.add(remember(h));
        return out;
    }

    /** ServerAdvancementManager.get: old callers received the Advancement instead of its holder. */
    public static Advancement get(ServerAdvancementManager manager, ResourceLocation id) {
        AdvancementHolder holder = manager.get(id);
        return holder == null ? null : remember(holder);
    }

    /** Keeps the id while a reload manager's advancement is not yet in the running server's published manager. */
    static Advancement remember(AdvancementHolder holder) {
        C32Advancements.remember(holder);
        return holder.value();
    }

    /**
     * Advancement.getId: the id of the holder of this very advancement: the server's (the dedicated server's, or the one
     * in this process in singleplayer), or the one the client received from the server it is on.
     */
    public static ResourceLocation id(Advancement advancement) {
        ResourceLocation known = C32Advancements.id(advancement); // the client's, handed to an old listener (client32)
        if (known != null) return known;
        Object game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance();
        MinecraftServer server = game instanceof MinecraftServer s ? s : null;
        if (server == null && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            server = Client.server();
        }
        ResourceLocation found = server == null ? null : find(advancement, server.getAdvancements().getAllAdvancements());
        if (found == null && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            found = find(advancement, Client.received());
        }
        if (found != null) return found;
        throw new IllegalStateException("the advancement " + advancement + " is neither one of the server's in this process "
                + "nor one received from a server, and since 1.20.2 an advancement no longer knows its id");
    }

    /** The id of the holder of this very object, not merely of an equal advancement; null if there is none. */
    static ResourceLocation find(Advancement advancement, Iterable<AdvancementHolder> holders) {
        for (AdvancementHolder h : holders) {
            if (h.value() == advancement) return h.id();
        }
        return null;
    }

    /**
     * Advancement.Builder.serializeToJson: the advancement the builder makes, written with the game's codec, so in the
     * format the running game reads (Tinkers' melting-recipe command writes it into a data pack for this game). The
     * id given to build is not part of what is written.
     */
    public static com.google.gson.JsonObject serializeToJson(Advancement.Builder builder) {
        Advancement a = builder.build(ResourceLocation.fromNamespaceAndPath("universalcraft", "serialized")).value();
        return Advancement.CODEC.encodeStart(WorldRegistries.current().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), a)
                .getOrThrow(IllegalStateException::new).getAsJsonObject();
    }

    /** Advancement.getRewards */
    public static net.minecraft.advancements.AdvancementRewards rewards(Advancement advancement) {
        return advancement.rewards();
    }

    /** AdvancementRewards.getRecipes: the ids of the recipes it unlocks, in its order. */
    public static ResourceLocation[] rewardRecipes(net.minecraft.advancements.AdvancementRewards rewards) {
        return rewards.recipes().stream().map(net.minecraft.resources.ResourceKey::location).toArray(ResourceLocation[]::new);
    }

    private static final class Client {
        static MinecraftServer server() { return net.minecraft.client.Minecraft.getInstance().getSingleplayerServer(); }

        static List<AdvancementHolder> received() {
            var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
            List<AdvancementHolder> out = new ArrayList<>();
            if (connection != null) {
                for (var node : connection.getAdvancements().getTree().nodes()) out.add(node.holder());
            }
            return out;
        }
    }
}
