package dev.universalcraft.client28;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;

import java.util.Set;
import java.util.function.Supplier;

/**
 * The copy for 26.4, where a command source has a permission set instead of a level and no longer answers suggestion
 * lookups (Fabric's source does, as a SuggestionContext). Its display name comes from the local player, its entity.
 * See the 1.21.10 copy.
 */
public class ClientCommandSource extends CommandSourceStack {
    private final FabricClientCommandSource fabric;

    public ClientCommandSource(FabricClientCommandSource fabric) {
        super(new Chat(fabric), fabric.getPosition(), fabric.getRotation(), null, fabric.permissions(), null, fabric.getEntity());
        this.fabric = fabric;
    }

    public FabricClientCommandSource fabric() {
        return fabric;
    }

    /** The chat is reached through the Fabric source on 26.4, which shows a client command's feedback there. */
    private record Chat(FabricClientCommandSource fabric) implements CommandSource {
        @Override
        public void sendSystemMessage(Component message) {
            fabric.sendFeedback(message);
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
        fabric.sendFeedback(message.get());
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
    public Set<ResourceKey<Level>> levels() {
        return fabric.levels();
    }

    @Override
    public HolderLookup.Provider holderLookups() {
        return fabric.holderLookups();
    }

    @Override
    public HolderGetter.Provider holderGetters() {
        return fabric.holderGetters();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return fabric.enabledFeatures();
    }
}
