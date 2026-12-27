package net.minecraftforge.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Makes Forge channels. The version strings and the predicates that accept the other side's version are kept but not
 * enforced: a player whose copy of a mod speaks another protocol version is not turned away as under Forge.
 */
public class NetworkRegistry {
    // Markers only: no version is ever compared, so their exact text does not matter.
    public static String ACCEPTVANILLA = "ALLOWVANILLA";
    static final String ABSENT_VERSION = "ABSENT";

    public static SimpleChannel newSimpleChannel(ResourceLocation name, Supplier<String> version, Predicate<String> clientAccepted, Predicate<String> serverAccepted) {
        return new SimpleChannel(name);
    }

    public static Predicate<String> acceptMissingOr(String version) {
        return acceptMissingOr(version::equals);
    }

    public static Predicate<String> acceptMissingOr(Predicate<String> test) {
        return test.or(ABSENT_VERSION::equals).or(ACCEPTVANILLA::equals);
    }

    public static class ChannelBuilder {
        private ResourceLocation name;
        private Supplier<String> version = () -> "";
        private Predicate<String> clientAccepted = v -> true;
        private Predicate<String> serverAccepted = v -> true;

        public static ChannelBuilder named(ResourceLocation name) {
            ChannelBuilder builder = new ChannelBuilder();
            builder.name = name;
            return builder;
        }

        public ChannelBuilder networkProtocolVersion(Supplier<String> version) {
            this.version = version;
            return this;
        }

        public ChannelBuilder clientAcceptedVersions(Predicate<String> accepted) {
            this.clientAccepted = accepted;
            return this;
        }

        public ChannelBuilder serverAcceptedVersions(Predicate<String> accepted) {
            this.serverAccepted = accepted;
            return this;
        }

        public SimpleChannel simpleChannel() {
            return newSimpleChannel(name, version, clientAccepted, serverAccepted);
        }
    }
}
