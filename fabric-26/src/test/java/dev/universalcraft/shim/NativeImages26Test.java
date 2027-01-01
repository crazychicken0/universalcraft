package dev.universalcraft.shim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeImages26Test {
    @Test
    void legacyBlendKeepsChannelOrderAndInterpolatesEveryChannel() {
        assertEquals(0xff123456, NativeImages26.blendAbgr(0xff123456, 0x00987abc));
        assertEquals(0xff987abc, NativeImages26.blendAbgr(0xff123456, 0xff987abc));
        assertEquals(0xbf7e0080, NativeImages26.blendAbgr(0xffff0000, 0x800000ff));
    }
}
