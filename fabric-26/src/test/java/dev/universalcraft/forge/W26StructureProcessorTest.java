package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.shim.W26StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class W26StructureProcessorTest {
    @Test
    void legacyProcessorHasAClassSuperclassAndReturnsItsRegisteredCodec() {
        MapCodec<?> codec = Codec.INT.fieldOf("value");
        LegacyProcessor processor = new LegacyProcessor(codec);

        assertTrue(processor instanceof StructureProcessor);
        assertSame(codec, processor.codec());
    }

    private static final class LegacyProcessor extends W26StructureProcessor {
        private final MapCodec<?> codec;

        private LegacyProcessor(MapCodec<?> codec) {
            this.codec = codec;
        }

        @SuppressWarnings("unused")
        public Object getType() {
            return codec;
        }
    }
}
