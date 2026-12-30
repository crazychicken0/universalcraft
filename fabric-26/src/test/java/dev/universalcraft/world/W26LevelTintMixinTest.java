package dev.universalcraft.world;

import dev.universalcraft.world.mixin26.W26LevelTintMixin;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class W26LevelTintMixinTest {
    @Test
    void levelCompatibilityMixinRestoresTheOldCommonTintGetterType() {
        assertTrue(BlockAndTintGetter.class.isAssignableFrom(W26LevelTintMixin.class));
    }
}
