package dev.universalcraft.forge;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

/**
 * tinkers17 (26.4): 1.20.1's Block.updateEntityMovementAfterFallOn(BlockGetter, Entity), which Entity.move called on
 * the block under an entity (getOnPosLegacy) after a vertical collision; the default stops the vertical movement and
 * slime blocks bounce instead. 26.1 replaced it with data (Block.getBounceRestitution) and
 * Entity.restituteMovementAfterCollisions. Mixins in dev.universalcraft.forge.mixin17 add the old method to Block
 * under the hook name below (adapt rule in tinkers17-26.rules) and call it where 1.20.1 did, for blocks whose class
 * overrides it; every other block keeps the game's own restitution.
 */
public final class T17Bounce {
    private T17Bounce() {
    }

    public static final String HOOK = "universalcraft$updateEntityMovementAfterFallOn";

    public interface FallOnHooks {
        void universalcraft$updateEntityMovementAfterFallOn(BlockGetter level, Entity entity);
    }

    public static boolean overrides(Block block) {
        return H26Hooks.overrides(block, HOOK, BlockGetter.class, Entity.class);
    }
}
