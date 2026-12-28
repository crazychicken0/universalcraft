package net.minecraftforge.server.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** A command argument taking one of an enum's names, sent to clients by the enum's class name. */
public class EnumArgument<T extends Enum<T>> implements SerializableArgument.BrigadierWrapper<T> {
    private static final DynamicCommandExceptionType INVALID =
            new DynamicCommandExceptionType(value -> Component.literal("Unknown value " + value));
    private final Class<T> type;

    private EnumArgument(Class<T> type) {
        this.type = type;
    }

    public static <R extends Enum<R>> EnumArgument<R> enumArgument(Class<R> type) {
        return new EnumArgument<>(type);
    }

    /** Not part of Forge: makes the argument known to the game, before its registries close. */
    public static void register() {
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, Identifier.fromNamespaceAndPath("forge", "enum"), Argument.TYPE);
    }

    @Override
    public T parse(StringReader reader) throws CommandSyntaxException {
        String name = reader.readUnquotedString();
        for (T value : type.getEnumConstants()) if (value.name().equals(name)) return value;
        throw INVALID.createWithContext(reader, name);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (T value : type.getEnumConstants()) if (value.name().toLowerCase(Locale.ROOT).startsWith(typed)) builder.suggest(value.name());
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return Arrays.stream(type.getEnumConstants()).limit(2).map(Enum::name).toList();
    }

    @Override
    public SerializableArgument<T> argument() {
        return new Argument<>(type);
    }

    /** The argument as the game sends it. */
    private static final class Argument<T extends Enum<T>> implements SerializableArgument.ContextFree<T> {
        private static final SerializableArgument.Type<Argument<?>> TYPE = new SerializableArgument.Type<>(
                Codec.STRING.fieldOf("enum").xmap(Argument::named, a -> a.type.getName()),
                StreamCodec.<RegistryFriendlyByteBuf, Argument<?>>of((buffer, a) -> buffer.writeUtf(a.type.getName()), buffer -> named(buffer.readUtf())));
        private final Class<T> type;

        private Argument(Class<T> type) {
            this.type = type;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static Argument<?> named(String name) {
            try {
                return new Argument(Class.forName(name, false, EnumArgument.class.getClassLoader()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("The server uses " + name + ", which is not here", e);
            }
        }

        @Override
        public T parse(StringReader reader) throws CommandSyntaxException {
            return new EnumArgument<>(type).parse(reader);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public SerializableArgument.Type<? extends SerializableArgument.ContextFree<T>> type() {
            return (SerializableArgument.Type) TYPE;
        }

        @Override
        public com.mojang.brigadier.arguments.ArgumentType<T> toBrigadier() {
            return new EnumArgument<>(type);
        }
    }
}