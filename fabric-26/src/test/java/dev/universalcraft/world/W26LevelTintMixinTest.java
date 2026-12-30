package dev.universalcraft.world;

import dev.universalcraft.world.mixin26.W26LevelTintMixin;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class W26LevelTintMixinTest {
    @Test
    void levelCompatibilityMixinRestoresTheOldCommonTintGetterType() {
        assertTrue(BlockAndTintGetter.class.isAssignableFrom(W26LevelTintMixin.class));
    }

    @Test
    void clientOnlyTintTypeIsNotLoadedByDedicatedServers() throws Exception {
        String config = new String(W26LevelTintMixinTest.class.getResourceAsStream("/universalcraft.world26.mixins.json").readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(config.contains("\"client\": [\"W26LevelTintMixin\"]"));
        assertFalse(config.contains("\"mixins\": [\"BlockDescriptionMixin\", \"StateDefinitionBuilderMixin\", \"W26SavedDataStorageAccess\", \"W26LevelTintMixin\"]"));
    }
}
