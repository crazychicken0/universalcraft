package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Advancement API expected by mods made before 1.21.2. */
public final class T14Advancements {
    private T14Advancements() { }

    public static Collection<Advancement> all(ServerAdvancementManager manager) {
        List<Advancement> out = new ArrayList<>();
        for (AdvancementHolder holder : manager.getAllAdvancements()) out.add(holder.value());
        return out;
    }

    public static Advancement get(ServerAdvancementManager manager, Identifier id) {
        AdvancementHolder holder = manager.get(id);
        return holder == null ? null : holder.value();
    }

    /** The id belongs to the holder after 1.20.2; search by identity for old callers. */
    public static Identifier id(Advancement advancement) {
        Identifier client = clientId(advancement);
        if (client != null) return client;
        Object game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance();
        MinecraftServer server = game instanceof MinecraftServer s ? s : null;
        if (server == null && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            server = Client.server();
        }
        Identifier found = server == null ? null : find(advancement, server.getAdvancements().getAllAdvancements());
        if (found == null && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            found = find(advancement, Client.received());
        }
        if (found != null) return found;
        throw new IllegalStateException("the advancement " + advancement + " is neither one of the server's in this process nor one received from a server");
    }

    private static Identifier clientId(Advancement advancement) {
        try {
            Class<?> type = Class.forName("dev.universalcraft.shim.C32Advancements", false, T14Advancements.class.getClassLoader());
            Method method = type.getMethod("id", Advancement.class);
            Object id = method.invoke(null, advancement);
            return id == null ? null : Identifier.parse(id.toString());
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static Identifier find(Advancement advancement, Iterable<AdvancementHolder> holders) {
        for (AdvancementHolder holder : holders) if (holder.value() == advancement) return holder.id();
        return null;
    }

    public static com.google.gson.JsonObject serializeToJson(Advancement.Builder builder) {
        Advancement advancement = builder.build(Identifier.fromNamespaceAndPath("universalcraft", "serialized")).value();
        return Advancement.CODEC.encodeStart(WorldRegistries.current().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), advancement)
                .getOrThrow(IllegalStateException::new).getAsJsonObject();
    }

    public static net.minecraft.advancements.AdvancementRewards rewards(Advancement advancement) {
        return advancement.rewards();
    }

    public static Identifier[] rewardRecipes(net.minecraft.advancements.AdvancementRewards rewards) {
        return rewards.recipes().stream().map(net.minecraft.resources.ResourceKey::identifier).toArray(Identifier[]::new);
    }

    private static final class Client {
        static MinecraftServer server() { return net.minecraft.client.Minecraft.getInstance().getSingleplayerServer(); }

        static List<AdvancementHolder> received() {
            var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
            List<AdvancementHolder> out = new ArrayList<>();
            if (connection != null) {
                for (var node : connection.getAdvancements().tree().roots()) out.add(node.holder());
                for (var node : connection.getAdvancements().tree().tasks()) out.add(node.holder());
            }
            return out;
        }
    }
}
