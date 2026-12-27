package dev.universalcraft.core;

import dev.universalcraft.shim.C32TooltipPart;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Area client32: the rules load, the client item hooks are listed as called, and 1.20.1's TooltipPart masks. */
class Client32Test {
    @Test
    void theClient32RulesLoad() throws IOException {
        assertNotNull(Rules.load());
    }

    @Test
    void theClientItemHooksAreListedAsCalled() throws IOException {
        String called;
        try (InputStream in = Client32Test.class.getResourceAsStream("/universalcraft/forge-hooks-called.txt")) {
            assertNotNull(in);
            called = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String hook : new String[] {"initializeClient(Ljava/util/function/Consumer;)V", "getDefaultTooltipHideFlags(Lnet/minecraft/world/item/ItemStack;)I",
                "shouldCauseReequipAnimation(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Z)Z",
                "shouldCauseBlockBreakReset(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"}) {
            assertTrue(called.contains("net/minecraft/world/item/Item " + hook), hook);
        }
    }

    @Test
    void tooltipPartMasksAreThoseOf1201() {
        int[] masks = {1, 2, 4, 8, 16, 32, 64, 128};
        assertEquals(masks.length, C32TooltipPart.values().length);
        for (int i = 0; i < masks.length; i++) assertEquals(masks[i], C32TooltipPart.values()[i].method_30269());
    }
}
