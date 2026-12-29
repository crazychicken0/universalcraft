package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;

/**
 * mantle27 (26.4): the old ArgumentTypeInfos (class rule in mantle27-26.rules). Forge's registerByClass tells the game
 * which info serializes a raw argument class; as in Forge the class must match exactly.
 */
public final class M27ArgumentTypeInfos {
    private static final Map<Class<?>, M27ArgumentTypeInfo<?, ?>> BY_CLASS = new HashMap<>();

    private M27ArgumentTypeInfos() { }

    public static synchronized <A extends ArgumentType<?>, T extends M27ArgumentTypeInfo.Template<A>, I extends M27ArgumentTypeInfo<A, T>> I registerByClass(Class<A> infoClass, I info) {
        BY_CLASS.put(infoClass, info);
        return info;
    }

    public static synchronized boolean isClassRecognized(Class<?> clazz) {
        return BY_CLASS.containsKey(clazz);
    }

    /** The info registered for this argument's class, or null. */
    public static synchronized M27ArgumentTypeInfo<?, ?> infoFor(ArgumentType<?> argument) {
        return BY_CLASS.get(argument.getClass());
    }

    /** The old ArgumentTypeInfos.byClass: throws for a class nobody registered, as the old game did. */
    public static M27ArgumentTypeInfo<?, ?> byClass(ArgumentType<?> argument) {
        M27ArgumentTypeInfo<?, ?> info = infoFor(argument);
        if (info == null) info = gameInfo(argument);
        if (info == null) throw new IllegalArgumentException("Unrecognized argument type " + argument + " (" + argument.getClass() + ")");
        return info;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <A extends ArgumentType<?>> M27ArgumentTypeInfo.Template<A> unpack(A argument) {
        return (M27ArgumentTypeInfo.Template<A>) ((M27ArgumentTypeInfo) byClass(argument)).unpack(argument);
    }

    private static final Map<SerializableArgument.Type<?>, GameInfo> GAME = new HashMap<>();

    /** The old game knew Brigadier's own types: the info of the game's wrapper of one, or null for any other class. */
    private static synchronized M27ArgumentTypeInfo<?, ?> gameInfo(ArgumentType<?> argument) {
        if (!(M27Arguments.wrap(argument) instanceof SerializableArgument.BrigadierWrapper<?> wrapper)) return null;
        return GAME.computeIfAbsent(wrapper.argument().type(), GameInfo::new);
    }

    /** A game argument type as the old info a mod's own argument type may hold another one with. */
    static final class GameInfo implements M27ArgumentTypeInfo<ArgumentType<?>, GameTemplate> {
        final SerializableArgument.Type<?> type;

        private GameInfo(SerializableArgument.Type<?> type) {
            this.type = type;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public void serializeToNetwork(GameTemplate template, FriendlyByteBuf buf) {
            SerializableArgument.BrigadierWrapper<?> wrapper = (SerializableArgument.BrigadierWrapper<?>) M27Arguments.wrap(template.argument);
            ((StreamCodec) type.streamCodec()).encode(buf, wrapper.argument());
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public GameTemplate deserializeFromNetwork(FriendlyByteBuf buf) {
            SerializableArgument<?> read = (SerializableArgument<?>) ((StreamCodec) type.streamCodec()).decode(buf);
            return new GameTemplate(read.toBrigadier(), this);
        }

        @Override
        public void serializeToJson(GameTemplate template, JsonObject json) { }

        @Override
        public GameTemplate unpack(ArgumentType<?> argument) {
            return new GameTemplate(argument, this);
        }
    }

    record GameTemplate(ArgumentType<?> argument, GameInfo type) implements M27ArgumentTypeInfo.Template<ArgumentType<?>> {
        @Override
        public ArgumentType<?> instantiate(CommandBuildContext context) {
            return argument;
        }
    }
}
