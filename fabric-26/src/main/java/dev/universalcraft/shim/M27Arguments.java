package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.commands.CommandBox;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * mantle27 (26.4): old mods' command arguments in 26.4's serializable form.
 * <ul>
 * <li>{@link #typeOf}: the SerializableArgument.Type held in the registry for a mod's {@link M27ArgumentTypeInfo}. Its
 * stream codec writes and reads the info's template, as the old command packet did; its map codec, which the game
 * only uses for the command report, writes the info's serializeToJson. The old info could not read JSON, so neither
 * can this codec.</li>
 * <li>{@link #wrap}: a raw argument type in the form the command tree the game sends needs. Brigadier's own types
 * become the game's wrappers of them (the old game serialized them itself); a mod's type whose class was registered
 * with registerByClass is unpacked into its template, as the old packet did; any other raw type is left to the game,
 * which refuses it, as the old game refused it with "Unrecognized argument type".</li>
 * <li>{@link #wrapSuggestions}: a raw suggestion provider, which the old game sent as minecraft:ask_server (it only
 * sent providers registered with SuggestionProviders by name, which 26.4 no longer has): it is a server-only
 * suggestion now, run on the server when the client asks.</li>
 * </ul>
 * The command tree the server parses with keeps the mod's own argument objects; only the tree sent to clients and used
 * for suggestions holds these.
 */
public final class M27Arguments {
    private static final Map<M27ArgumentTypeInfo<?, ?>, SerializableArgument.Type<OldArgument>> TYPES = new ConcurrentHashMap<>();

    private M27Arguments() { }

    /**
     * The old DimensionArgument constructor (rule in mantle27-26.rules): 26.4 has a singleton, and the command packet
     * can only encode that instance. Giving it back lets the old code pass it to {@link #argument}, which wraps it for
     * Brigadier.
     */
    public static DimensionArgument dimension() {
        return DimensionArgument.INSTANCE;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static SerializableArgument.Type<OldArgument> typeOf(M27ArgumentTypeInfo<?, ?> info) {
        // Brigadier's own types are the game's registered ones.
        if (info instanceof M27ArgumentTypeInfos.GameInfo game) return (SerializableArgument.Type) game.type;
        return TYPES.computeIfAbsent(info, i -> new SerializableArgument.Type<>(mapCodec(i), streamCodec(i)));
    }

    /** The info a registered type stands for, or null if it is not one of these. */
    public static M27ArgumentTypeInfo<?, ?> infoOf(Object type) {
        for (Map.Entry<M27ArgumentTypeInfo<?, ?>, SerializableArgument.Type<OldArgument>> e : TYPES.entrySet()) {
            if (e.getValue() == type) return e.getKey();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StreamCodec<RegistryFriendlyByteBuf, OldArgument> streamCodec(M27ArgumentTypeInfo<?, ?> info) {
        M27ArgumentTypeInfo raw = info;
        return StreamCodec.of((buf, argument) -> raw.serializeToNetwork(argument.template, buf),
                buf -> new OldArgument(info, (M27ArgumentTypeInfo.Template<?>) raw.deserializeFromNetwork(buf), null));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MapCodec<OldArgument> mapCodec(M27ArgumentTypeInfo<?, ?> info) {
        M27ArgumentTypeInfo raw = info;
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.empty();
            }

            @Override
            public <T> DataResult<OldArgument> decode(DynamicOps<T> ops, MapLike<T> input) {
                return DataResult.error(() -> "The old argument type info " + info + " cannot be read from JSON");
            }

            @Override
            public <T> RecordBuilder<T> encode(OldArgument input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                JsonObject json = new JsonObject();
                raw.serializeToJson(input.template, json);
                for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                    prefix.add(e.getKey(), JsonOps.INSTANCE.convertTo(ops, e.getValue()));
                }
                return prefix;
            }
        };
    }

    /** The serializable form of a raw argument type, or null to leave it as it is (see the class comment). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ArgumentType<?> wrap(ArgumentType<?> type) {
        if (type == null) return null;
        if (type instanceof CarriedEnum<?>) return type;
        // A 26.4 wrapper may itself be rejected by Fabric's command registration bridge in some converted call paths.
        // Recreate the Brigadier-facing wrapper from its serializable argument so validation sees the canonical type.
        if (type instanceof SerializableArgument.BrigadierWrapper<?> wrapper) return wrapper.argument().toBrigadier();
        if (type instanceof BoolArgumentType) return BooleanArgument.bool();
        if (type instanceof IntegerArgumentType t) return IntegerArgument.integer(t.getMinimum(), t.getMaximum());
        if (type instanceof LongArgumentType t) return LongArgument.longArg(t.getMinimum(), t.getMaximum());
        if (type instanceof FloatArgumentType t) return FloatArgument.floatArg(t.getMinimum(), t.getMaximum());
        if (type instanceof DoubleArgumentType t) return DoubleArgument.doubleArg(t.getMinimum(), t.getMaximum());
        if (type instanceof StringArgumentType t) {
            return switch (t.getType()) {
                case SINGLE_WORD -> StringArgument.word();
                case QUOTABLE_PHRASE -> StringArgument.string();
                case GREEDY_PHRASE -> StringArgument.greedyString();
            };
        }
        if (type.getClass().getName().equals("net.neoforged.neoforge.server.command.EnumArgument")) {
            return carriedEnum(type);
        }
        M27ArgumentTypeInfo info = M27ArgumentTypeInfos.infoFor(type);
        if (info == null) return null;
        return new Wrapper(new OldArgument(info, (M27ArgumentTypeInfo.Template<?>) info.unpack(type), type));
    }

    /** A carried NeoForge enum keeps its Brigadier behavior, using the registered Forge enum type on the wire. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> SerializableArgument.BrigadierWrapper<T> carriedEnum(ArgumentType<T> original) {
        try {
            var field = original.getClass().getDeclaredField("enumClass");
            field.setAccessible(true);
            if (field.get(original) instanceof Class<?> type && type.isEnum()) {
                SerializableArgument<T> template = net.minecraftforge.server.command.EnumArgument.enumArgument((Class) type).argument();
                return new CarriedEnum<>(original, template);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Cannot read the enum type of " + original.getClass().getName(), e);
        }
        throw new IllegalArgumentException("Expected an enum class in " + original.getClass().getName());
    }

    private record CarriedEnum<T>(ArgumentType<T> original, SerializableArgument<T> argument)
            implements SerializableArgument.BrigadierWrapper<T> {
        @Override
        public T parse(StringReader reader) throws CommandSyntaxException {
            return original.parse(reader);
        }

        @Override
        public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
            return original.listSuggestions(context, builder);
        }

        @Override
        public Collection<String> getExamples() {
            return original.getExamples();
        }
    }

    /**
     * Commands.argument(name, type) for mods made before 26.1 (rule in mantle27-26.rules): Fabric API refuses a raw
     * type there, so it is given its serializable form first. The server's own tree then holds it too; parsing goes to
     * the mod's argument all the same.
     */
    public static <T> RequiredArgumentBuilder<CommandSourceStack, T> argument(String name, Object type) {
        ArgumentType<T> bridged;
        if (type instanceof SerializableArgument.BrigadierWrapper<?> wrapper) {
            bridged = (ArgumentType<T>) wrap(wrapper);
        } else if (type instanceof SerializableArgument<?> serializable) {
            bridged = (ArgumentType<T>) serializable.toBrigadier();
        } else if (type instanceof ArgumentType<?> raw) {
            ArgumentType<?> wrapped = wrap(raw);
            bridged = (ArgumentType<T>) (wrapped == null ? raw : wrapped);
        } else {
            throw new IllegalArgumentException("Unsupported command argument " + type);
        }
        return Commands.argument(name, bridged);
    }

    /**
     * RequiredArgumentBuilder.suggests(provider) for mods made before 26.1 (rule in mantle27-26.rules): Fabric API
     * refuses a raw provider there, so it becomes a server-only suggestion first, as the old game sent it.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <S, T> RequiredArgumentBuilder<S, T> suggests(RequiredArgumentBuilder<S, T> builder, SuggestionProvider<S> provider) {
        SuggestionProvider wrapped = wrapSuggestions(provider);
        return builder.suggests(wrapped != null ? wrapped : provider);
    }

    /** A raw suggestion provider as a server-only suggestion, or null to leave it as it is. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static SuggestionProvider<?> wrapSuggestions(SuggestionProvider<?> provider) {
        if (provider == null || provider instanceof CustomSuggestion.BrigadierWrapper<?>) return null;
        return new CustomSuggestion.BrigadierWrapper(new OldSuggestions(provider));
    }

    /** An old mod's argument: its info, its template, and the argument itself where it is known (on the server). */
    public static final class OldArgument implements SerializableArgument<Object> {
        final M27ArgumentTypeInfo<?, ?> info;
        final M27ArgumentTypeInfo.Template<?> template;
        private volatile ArgumentType<?> argument;

        OldArgument(M27ArgumentTypeInfo<?, ?> info, M27ArgumentTypeInfo.Template<?> template, ArgumentType<?> argument) {
            this.info = info;
            this.template = template;
            this.argument = argument;
        }

        public M27ArgumentTypeInfo.Template<?> template() {
            return template;
        }

        /** The mod's argument; one read from the network is made from its template, as the old client did. */
        public ArgumentType<?> argument(FeatureFlagSet features) {
            ArgumentType<?> a = argument;
            if (a == null) argument = a = template.instantiate(CommandBuildContext.simple(features));
            return a;
        }

        ArgumentType<?> known() {
            return argument;
        }

        @Override
        public Object parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
            return argument(context.enabledFeatures()).parse(reader);
        }

        @Override
        public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
            return argument(context.getSource().enabledFeatures()).listSuggestions(context, builder);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public SerializableArgument.Type<? extends SerializableArgument<Object>> type() {
            return (SerializableArgument.Type) typeOf(info);
        }

        @Override
        public ArgumentType<Object> toBrigadier() {
            return new Wrapper(this);
        }

        @Override
        public Collection<String> getExamples() {
            ArgumentType<?> a = argument;
            return (a != null ? a : argument(FeatureFlags.DEFAULT_FLAGS)).getExamples();
        }

        @Override
        public String toString() {
            return "OldArgument[" + (argument != null ? argument : template) + "]";
        }
    }

    /** The Brigadier side of an {@link OldArgument}: parses with the mod's own argument. */
    public static final class Wrapper implements SerializableArgument.BrigadierWrapper<Object> {
        private final OldArgument argument;

        Wrapper(OldArgument argument) {
            this.argument = argument;
        }

        @Override
        public SerializableArgument<Object> argument() {
            return argument;
        }

        @Override
        public Object parse(StringReader reader) throws CommandSyntaxException {
            ArgumentType<?> known = argument.known();
            return known != null ? known.parse(reader) : argument.parse(reader, CommandBox.grabParseContext());
        }

        @Override
        public <S> Object parse(StringReader reader, S source) throws CommandSyntaxException {
            return source instanceof ParseContext context ? argument.parse(reader, context) : parse(reader);
        }

        @Override
        public String toString() {
            return "Wrapper[" + argument + "]";
        }
    }

    /**
     * A raw suggestion provider, run on the server. The old server ran it with the asking player's CommandSourceStack,
     * which was also the SharedSuggestionProvider mods' providers expected; 26.4 gives a suggestion context, which is
     * no CommandSourceStack. Providers written for the shared type (now SuggestionContext) get it as it is; one that
     * casts its source to CommandSourceStack is run again with the player's command source.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static final class OldSuggestions implements ServerOnlyCustomSuggestion {
        private final SuggestionProvider provider;

        OldSuggestions(SuggestionProvider<?> provider) {
            this.provider = provider;
        }

        @Override
        public CompletableFuture<Suggestions> generate(MinecraftServer server, CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder)
                throws CommandSyntaxException {
            try {
                return provider.getSuggestions(context, builder);
            } catch (ClassCastException e) {
                if (context.getSource() instanceof ServerPlayerSuggestionContext s && s.entity() instanceof ServerPlayer player) {
                    return provider.getSuggestions(((CommandContext) context).copyFor(player.createCommandSourceStack()), builder.restart());
                }
                throw e;
            }
        }

        @Override
        public String toString() {
            return "OldSuggestions[" + provider + "]";
        }
    }
}
