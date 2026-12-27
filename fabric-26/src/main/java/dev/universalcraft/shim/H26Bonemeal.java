package dev.universalcraft.shim;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;

/**
 * hooks26 (26.4): BonemealableBlock's methods gained a BonemealSource. Calls written for 1.21.10, super calls included,
 * give INTERACTION, the source of bone meal used by hand or dispenser (the uses 1.21.10 knew); see hooks26-26.rules.
 */
public final class H26Bonemeal {
    private H26Bonemeal() { }

    public static BonemealSource interaction(LevelReader level) {
        return BonemealSource.INTERACTION;
    }
}