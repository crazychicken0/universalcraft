package dev.universalcraft.join;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.FabricServerConfigurationPacketListenerImpl;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.players.NameAndId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Before the registries are compared, a server names its mods, asks the joining game what it has of them, and sends
 * away a game that does not fit with words the player understands ({@link JoinRules}). The loader names the version
 * ({@code uc.version}) and the jars of converted and UniversalCraft mods ({@code uc.sharedJars}); other Fabric mods
 * decide for themselves where they are needed.
 */
public final class JoinCheck implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("universalcraft");

    /** Both ways: the server's question and the player's answer. */
    public record Hello(JoinRules.Game game) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Hello> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("universalcraft", "join"));
        static final StreamCodec<FriendlyByteBuf, Hello> CODEC = StreamCodec.of(Hello::write, Hello::read);

        private static void write(FriendlyByteBuf buf, Hello hello) {
            buf.writeBoolean(hello.game.loader());
            buf.writeUtf(hello.game.version());
            buf.writeVarInt(hello.game.mods().size());
            for (JoinRules.Mod m : hello.game.mods()) {
                buf.writeUtf(m.id());
                buf.writeUtf(m.version());
                buf.writeUtf(m.name());
            }
        }

        private static Hello read(FriendlyByteBuf buf) {
            boolean loader = buf.readBoolean();
            String version = buf.readUtf(256);
            int n = buf.readVarInt();
            List<JoinRules.Mod> mods = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                mods.add(new JoinRules.Mod(buf.readUtf(256), buf.readUtf(256), buf.readUtf(256)));
            }
            return new Hello(new JoinRules.Game(loader, version, mods));
        }

        @Override
        public CustomPacketPayload.Type<Hello> type() {
            return TYPE;
        }
    }

    private static final ConfigurationTask.Type TASK = new ConfigurationTask.Type("universalcraft:join");

    /** The server's side: the mods it converted or loaded as UniversalCraft mods, which every player needs. */
    static JoinRules.Game shared() {
        List<Path> shared = new ArrayList<>();
        for (String p : System.getProperty("uc.sharedJars", "").split(File.pathSeparator)) {
            if (!p.isEmpty()) {
                shared.add(Path.of(p));
            }
        }
        return game(mod -> mod.getOrigin().getKind() == ModOrigin.Kind.PATH
                && mod.getOrigin().getPaths().stream().anyMatch(p -> among(p, shared)));
    }

    /**
     * This game, with those of its mods that are wanted. A player answers with whatever it has of the server's mods,
     * however they got into its game.
     */
    static JoinRules.Game game(Predicate<ModContainer> wanted) {
        List<JoinRules.Mod> mods = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (wanted.test(mod)) {
                mods.add(new JoinRules.Mod(mod.getMetadata().getId(), mod.getMetadata().getVersion().getFriendlyString(), mod.getMetadata().getName()));
            }
        }
        mods.sort(Comparator.comparing(JoinRules.Mod::id));
        // the loader names its version; installed as a Fabric mod there is only the mod's own
        String loader = System.getProperty("uc.version");
        String version = loader != null ? loader : FabricLoader.getInstance().getModContainer("universalcraft")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        return new JoinRules.Game(loader != null, version, mods);
    }

    private static boolean among(Path path, List<Path> jars) {
        for (Path jar : jars) {
            try {
                if (Files.isSameFile(path, jar)) {
                    return true;
                }
            } catch (java.io.IOException e) {
                LOG.debug("cannot compare {} and {}", path, jar, e);
            }
        }
        return false;
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundConfiguration().register(Hello.TYPE, Hello.CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(Hello.TYPE, Hello.CODEC);
        Identifier first = Identifier.fromNamespaceAndPath("universalcraft", "join");
        // Ahead of Fabric's registry comparison, whose message lists ids instead of saying what to install.
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register(first, (handler, server) -> {
            if (server.isSingleplayerOwner(new NameAndId(handler.getOwner()))) {
                return;
            }
            JoinRules.Game mine = shared();
            if (ServerConfigurationNetworking.canSend(handler, Hello.TYPE)) {
                ((FabricServerConfigurationPacketListenerImpl) handler).addTask(new ConfigurationTask() {
                    @Override
                    public void start(Consumer<Packet<?>> send) {
                        send.accept(ServerConfigurationNetworking.createClientboundPacket(new Hello(mine)));
                    }

                    @Override
                    public ConfigurationTask.Type type() {
                        return TASK;
                    }
                });
            } else if (!mine.mods().isEmpty()) {
                LOG.info("Refused a player without UniversalCraft, or with an older one");
                handler.disconnect(Component.literal(JoinRules.noAnswer(mine)));
            }
        });
        ServerConfigurationNetworking.registerGlobalReceiver(Hello.TYPE, (theirs, context) -> {
            String problem = JoinRules.problem(shared(), theirs.game());
            if (problem == null) {
                ((FabricServerConfigurationPacketListenerImpl) context.packetListener()).completeTask(TASK);
            } else {
                LOG.info("Refused a player: {}", problem.replace('\n', ' '));
                context.packetListener().disconnect(Component.literal(problem));
            }
        });
    }
}
