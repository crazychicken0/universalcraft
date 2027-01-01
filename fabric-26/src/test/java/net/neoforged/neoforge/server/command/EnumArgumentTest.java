package net.neoforged.neoforge.server.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.universalcraft.shim.M27Arguments;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class EnumArgumentTest {
    enum Mode { RED, DARK_BLUE, GREEN }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void carriedEnumKeepsItsServerBehaviorAndUsesTheRegisteredEnumWireType() throws CommandSyntaxException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var original = new EnumArgument(Mode.class);
        var server = M27Arguments.<Mode>argument("mode", original).getType();
        assertSame(Mode.RED, server.parse(new StringReader("RED")));
        assertTrue(original.parsed);
        assertEquals(original.getExamples(), server.getExamples());
        assertSame(server, M27Arguments.wrap(server));
        assertEquals("DARK_BLUE", server.listSuggestions(null, new SuggestionsBuilder("blue", 0))
                .join().getList().getFirst().getText());

        var argument = SerializableArgument.unwrapOrThrow(server);
        assertSame(net.minecraftforge.server.command.EnumArgument.enumArgument(Mode.class).argument().type(), argument.type());
        StreamCodec<RegistryFriendlyByteBuf, SerializableArgument<?>> wire = (StreamCodec) argument.type().streamCodec();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            wire.encode(buffer, argument);
            var client = wire.decode(buffer).toBrigadier();
            assertSame(Mode.DARK_BLUE, client.parse(new StringReader("DARK_BLUE")));
            assertThrows(CommandSyntaxException.class, () -> client.parse(new StringReader("dark_blue")));
            assertEquals("GREEN", client.listSuggestions(null, new SuggestionsBuilder("gr", 0))
                    .join().getList().getFirst().getText());
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void oldDimensionArgumentConstructorUsesTheCanonicalWireInstance() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        DimensionArgument argument = M27Arguments.dimension();
        assertSame(DimensionArgument.INSTANCE, argument);
        var server = M27Arguments.argument("dimension", argument).getType();
        SerializableArgument<?> serializable = SerializableArgument.unwrapOrThrow(server);
        assertSame(DimensionArgument.INSTANCE, serializable);
        @SuppressWarnings({"rawtypes", "unchecked"})
        StreamCodec<RegistryFriendlyByteBuf, SerializableArgument<?>> wire = (StreamCodec) serializable.type().streamCodec();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            wire.encode(buffer, serializable);
            assertSame(DimensionArgument.INSTANCE, wire.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void malformedAndUnrelatedArgumentsDoNotGetSerializableEnumTypes() {
        assertThrows(IllegalArgumentException.class, () -> M27Arguments.wrap(new EnumArgument(String.class)));
        ArgumentType<Mode> unregistered = reader -> Mode.RED;
        assertNull(M27Arguments.wrap(unregistered));
        assertThrows(UnsupportedOperationException.class, () -> SerializableArgument.castOrThrow(unregistered));
    }
}

/** Test-only stand-in for the 1.21.1 API supplied by the user's NeoForge jar. */
final class EnumArgument implements ArgumentType<EnumArgumentTest.Mode> {
    private final Class<?> enumClass;
    boolean parsed;

    EnumArgument(Class<?> enumClass) {
        this.enumClass = enumClass;
    }

    @Override
    public EnumArgumentTest.Mode parse(StringReader reader) {
        parsed = true;
        return EnumArgumentTest.Mode.valueOf(reader.readUnquotedString());
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        return builder.suggest("DARK_BLUE").buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("RED", "DARK_BLUE", "GREEN");
    }
}
