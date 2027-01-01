package dev.universalcraft.forge;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.shim.W26World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class W26StringResolverCodecTest {
    private enum Book { SIMPLE, FIELD }

    @Test
    void oldStringResolverOrderRoundTrips() {
        Codec<Book> codec = W26World.stringResolverCodec(Book::name, Book::valueOf);

        assertEquals(Book.FIELD, codec.parse(JsonOps.INSTANCE, new JsonPrimitive("FIELD")).getOrThrow());
        assertEquals(new JsonPrimitive("SIMPLE"), codec.encodeStart(JsonOps.INSTANCE, Book.SIMPLE).getOrThrow());
    }
}
