package dev.universalcraft.shim;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class M26BlockEntityBuilderTest {
    @BeforeAll
    static void game() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void takesABlockNamedTwiceAsTheOldBuilderDid() {
        assertDoesNotThrow(() -> M26BlockEntityBuilder.<BlockEntity>method_20528((pos, state) -> null, Blocks.STONE, Blocks.DIRT, Blocks.STONE));
    }
}
