package dev.universalcraft.shim;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.datafixers.util.Either;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.NbtTagArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * tinkers23 (26.4): the command argument types 26.4 removed or changed. They complete nothing while typing.
 * Rules: tinkers23-26.rules.
 */
public final class T23Arguments {
    private static final SerializableArgument.Type<Key> KEY = type(Key::new, k -> k.registry);
    private static final SerializableArgument.Type<OrTag> OR_TAG = type(OrTag::new, t -> t.registry);

    private T23Arguments() {
    }

    /** At start, before the registries close. */
    public static void register() {
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, Identifier.parse("universalcraft:resource_key"), KEY);
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, Identifier.parse("universalcraft:resource_or_tag_key"), OR_TAG);
    }

    private static <A extends SerializableArgument<?>> SerializableArgument.Type<A> type(
            Function<ResourceKey<? extends Registry<?>>, A> make, Function<A, ResourceKey<? extends Registry<?>>> registry) {
        return new SerializableArgument.Type<>(
                Identifier.CODEC.fieldOf("registry").xmap(id -> make.apply(ResourceKey.createRegistryKey(id)), a -> registry.apply(a).identifier()),
                Identifier.STREAM_CODEC.map(id -> make.apply(ResourceKey.createRegistryKey(id)), a -> registry.apply(a).identifier()));
    }

    /** ResourceKeyArgument.key: an id, answered as a key of the registry. */
    public static ArgumentType<ResourceKey<?>> resourceKey(ResourceKey<? extends Registry<?>> registry) {
        return new Key(registry).toBrigadier();
    }

    /** ResourceOrTagKeyArgument.resourceOrTagKey: an id, or #tag. */
    public static ArgumentType<Result<?>> resourceOrTagKey(ResourceKey<? extends Registry<?>> registry) {
        return new OrTag(registry).toBrigadier();
    }

    /** ResourceOrTagKeyArgument.getResourceOrTagKey */
    @SuppressWarnings("unchecked")
    public static <T> Result<T> getResourceOrTagKey(CommandContext<?> context, String name, ResourceKey<Registry<T>> registry,
                                                    DynamicCommandExceptionType wrong) throws CommandSyntaxException {
        Result<?> result = context.getArgument(name, Result.class);
        boolean fits = result.unwrap().map(k -> k.isFor(registry), t -> t.isFor(registry));
        if (!fits) {
            throw wrong.create(result.unwrap().map(k -> k.identifier().toString(), t -> "#" + t.location()));
        }
        return (Result<T>) result;
    }

    /** NbtTagArgument.nbtTag returns a plain argument type now. */
    public static ArgumentType<Tag> nbtTag() {
        return NbtTagArgument.nbtTag();
    }

    /** Forge's ModIdArgument.modIdArgument: a mod id, which is a single word. */
    public static ArgumentType<String> modId() {
        return StringArgumentType.word();
    }

    /** ResourceOrTagKeyArgument.Result */
    public interface Result<T> extends Predicate<Holder<T>> {
        Either<ResourceKey<T>, TagKey<T>> unwrap();
    }

    private record Key(ResourceKey<? extends Registry<?>> registry) implements SerializableArgument<ResourceKey<?>> {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public ResourceKey<?> parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
            return ResourceKey.create((ResourceKey) registry, Identifier.read(reader));
        }

        @Override
        public SerializableArgument.Type<Key> type() {
            return KEY;
        }
    }

    private record OrTag(ResourceKey<? extends Registry<?>> registry) implements SerializableArgument<Result<?>> {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public Result<?> parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
            if (reader.canRead() && reader.peek() == '#') {
                reader.skip();
                return of(Either.right(TagKey.create((ResourceKey) registry, Identifier.read(reader))));
            }
            return of(Either.left(ResourceKey.create((ResourceKey) registry, Identifier.read(reader))));
        }

        private static <T> Result<T> of(Either<ResourceKey<T>, TagKey<T>> either) {
            return new Result<>() {
                @Override
                public Either<ResourceKey<T>, TagKey<T>> unwrap() {
                    return either;
                }

                @Override
                public boolean test(Holder<T> holder) {
                    return either.map(holder::is, holder::is);
                }
            };
        }

        @Override
        public SerializableArgument.Type<OrTag> type() {
            return OR_TAG;
        }
    }
}