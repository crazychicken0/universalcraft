package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InputKeysTest {
    @Test
    void legacyKeyboardSwitchPrefixesStillResolveToTheOriginalGlfwKeys() {
        assertEquals(90, InputKeys.valueOf(InputKeys.namedKey("scancode.z")));
        assertEquals(75, InputKeys.valueOf(InputKeys.namedKey("scancode.k")));
        assertEquals(82, InputKeys.valueOf(InputKeys.namedKey("scancode.r")));
        assertEquals(301, InputKeys.valueOf(InputKeys.namedKey("scancode.f12")));
    }

    @Test
    void rawScancodesAndNamedKeysKeepTheirSeparateMeanings() {
        assertEquals(4, InputKeys.namedKey("scancode.4").getValue());
        assertEquals(52, InputKeys.valueOf(InputKeys.namedKey("key.keyboard.4")));
        assertSame(InputConstants.getKey("key.mouse.right"), InputKeys.namedKey("key.mouse.right"));
        assertThrows(IllegalArgumentException.class, () -> InputKeys.namedKey("scancode.not-a-key"));
    }
}
