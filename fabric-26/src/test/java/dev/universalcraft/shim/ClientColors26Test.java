package dev.universalcraft.shim;

import net.minecraft.client.color.block.BlockTintSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ClientColors26Test {
    @Test
    void looksUpOriginalTintAcrossLayers() {
        BlockTintSource first = state -> 0xff149f4d;
        BlockTintSource second = state -> 0xffb3376c;
        ClientBlockColor color = ClientColors26.legacyColor(List.of(first, second));

        assertEquals(0xff149f4d, color.getColor(null, null, null, 0));
        assertEquals(0xffb3376c, color.getColor(null, null, null, 1));
        assertEquals(-1, color.getColor(null, null, null, 2));
        assertEquals(-1, color.getColor(null, null, null, -1));
    }

    @Test
    void preservesCallbackRegisteredByAnOlderMod() {
        ClientBlockColor original = (state, level, pos, index) -> index;

        assertSame(original, ClientColors26.legacyColor(new ClientColors26.Tints(original, null)));
    }

    @Test
    void neoForgeColoursAnswerBothInterfaces() {
        N21BlockColor neo = (state, level, pos, index) -> index + 7;
        ClientBlockColor asForge = ClientColors26.legacyColor(new ClientColors26.Tints(neo, null));
        assertEquals(7, asForge.getColor(null, null, null, 0));
        assertEquals(9, asForge.getColor(null, null, null, 2));

        var both = new ClientColors26.Both(neo);
        assertEquals(8, ((N21BlockColor) both).getColor(null, null, null, 1));
        assertEquals(8, ((ClientBlockColor) both).getColor(null, null, null, 1));
    }
}
