package dev.universalcraft.client28;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Forge's ClientCommandSourceStack, made from the source Fabric API runs a client command with. As with Forge: the
 * local player as the entity, at its position and rotation, with its permission level, name and display name, and no
 * server level or server (asking for either throws, as Forge's did). Success messages go to the chat, as Forge's did
 * through the local player; failures go to the chat in red through the command source, as the old Entity, which was a
 * command source, did. The suggestion lookups Forge answered from the client's connection are answered by the Fabric
 * source, which answers them from the same place.
 */
public class ClientCommandSource extends CommandSourceStack {
    private final FabricClientCommandSource fabric;

    public ClientCommandSource(FabricClientCommandSource fabric) {
        super(new Chat(), fabric.getPosition(), fabric.getRotation(), null, fabric.getPlayer().getPermissionLevel(),
                fabric.getPlayer().getName().getString(), fabric.getPlayer().getDisplayName(), null, fabric.getEntity());
        this.fabric = fabric;
    }

    /** The Fabric source this was made from. */
    public FabricClientCommandSource fabric() {
        return fabric;
    }

    /** The old local player as a command source: system messages go to the chat; it accepted every kind of feedback. */
    private static final class Chat implements CommandSource {
        @Override
        public void sendSystemMessage(Component message) {
            Minecraft.getInstance().gui.getChat().addMessage(message);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return true;
        }
    }

    @Override
    public void sendSuccess(Supplier<Component> message, boolean informAdmins) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) Minecraft.getInstance().gui.getChat().addMessage(message.get());
    }

    @Override
    public ServerLevel getLevel() {
        throw new UnsupportedOperationException("Attempted to get server level from a client command source");
    }

    @Override
    public MinecraftServer getServer() {
        throw new UnsupportedOperationException("Attempted to get server from a client command source");
    }

    @Override
    public Collection<String> getOnlinePlayerNames() {
        return fabric.getOnlinePlayerNames();
    }

    @Override
    public Collection<String> getAllTeams() {
        return fabric.getAllTeams();
    }

    @Override
    public java.util.stream.Stream<ResourceLocation> getAvailableSounds() {
        return fabric.getAvailableSounds();
    }

    @Override
    public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
        return fabric.customSuggestion(context);
    }

    @Override
    public CompletableFuture<Suggestions> suggestRegistryElements(ResourceKey<? extends Registry<?>> registry, ElementSuggestionType type,
            SuggestionsBuilder builder, CommandContext<?> context) {
        return fabric.suggestRegistryElements(registry, type, builder, context);
    }

    @Override
    public Set<ResourceKey<Level>> levels() {
        return fabric.levels();
    }

    @Override
    public RegistryAccess registryAccess() {
        return fabric.registryAccess();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return fabric.enabledFeatures();
    }
}
