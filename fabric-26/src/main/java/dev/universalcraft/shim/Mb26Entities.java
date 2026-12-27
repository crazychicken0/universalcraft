package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** members26: 26.4-only translations for entity and block-state members (members26-26.rules). */
public final class Mb26Entities {
    private Mb26Entities() { }

    /** randomTeleport(x, y, z, effects): 26.4 adds a predicate of forbidden destination blocks; the old method had none. */
    public static boolean randomTeleport(LivingEntity e, double x, double y, double z, boolean effects) {
        return e.randomTeleport(x, y, z, effects, s -> false);
    }

    /** Entity.wasEyeInWater: whether the eyes are in water (26.4 keeps only the current tick's fluids on the eyes). */
    public static boolean wasEyeInWater(Entity e) {
        return e.isEyeInFluid(FluidTags.WATER);
    }

    /** BlockState.spawnAfterBreak(level, pos, tool, dropXp): 26.4 adds the breaking entity, which the old call did not know. */
    public static void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        state.spawnAfterBreak(level, pos, tool, dropXp, null);
    }
}
