package net.minecraftforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

/** Forge's extra water sources for farmland. No mod can add one here, so there are none. */
public final class FarmlandWaterManager {
    private FarmlandWaterManager() {
    }

    public static boolean hasBlockWaterTicket(LevelReader level, BlockPos pos) {
        return false;
    }
}