package dev.universalcraft.shim;

import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.Optional;

/** tinkers18 (26.4 only). Rules: tinkers18-26.rules. */
public final class T18Shims26 {
    private T18Shims26() {
    }

    /** 1.20.1 leaves played no ambient sound. */
    public static <T> Optional<T> noLeafSound(BlockBehaviour.Properties properties) {
        return Optional.empty();
    }
}
