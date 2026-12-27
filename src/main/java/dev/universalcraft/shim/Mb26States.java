package dev.universalcraft.shim;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * members26: Forge's BlockState methods (IForgeBlockState) and Entity.isInvulnerableTo of 1.20.1 (rules in
 * members26.rules). A block of an old mod that overrides the Forge hook is asked (Mb26Forge); otherwise Forge's default.
 */
public final class Mb26States {
    private static final Class<?>[] HARVEST = {BlockState.class, BlockGetter.class, BlockPos.class, Player.class};
    private static final Class<?>[] DESTROYED = {BlockState.class, Level.class, BlockPos.class, Player.class, boolean.class, FluidState.class};
    private static final Class<?>[] SLIME = {BlockState.class};
    private static final Class<?>[] FRICTION = {BlockState.class, LevelReader.class, BlockPos.class, Entity.class};
    private static final Class<?>[] VERTICAL = {BlockState.class, BlockGetter.class, BlockPos.class, Entity.class};

    private Mb26States() { }

    private static Method hook(BlockState state, String name, Class<?>[] params) {
        return Mb26Forge.hook(Block.class, state.getBlock().getClass(), name, params);
    }

    /**
     * canHarvestBlock: Forge's default asks whether the block needs a tool and the player holds one (Forge also posted
     * PlayerEvent.HarvestCheck, which the layer does not have; without listeners the answer is the same).
     */
    public static boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        Method m = hook(state, "canHarvestBlock", HARVEST);
        if (m != null) return (Boolean) Mb26Forge.call(m, state.getBlock(), new Object[]{state, level, pos, player});
        return !state.requiresCorrectToolForDrops() || player.hasCorrectToolForDrops(state);
    }

    /** onDestroyedByPlayer: Forge's default runs playerWillDestroy, then puts the fluid's block in its place. */
    public static boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        Method m = hook(state, "onDestroyedByPlayer", DESTROYED);
        if (m != null) return (Boolean) Mb26Forge.call(m, state.getBlock(), new Object[]{state, level, pos, player, willHarvest, fluid});
        state.getBlock().playerWillDestroy(level, pos, state, player);
        return level.setBlock(pos, fluid.createLegacyBlock(), level.isClientSide() ? 11 : 3);
    }

    /** isSlimeBlock: Forge's default is the slime block itself. */
    public static boolean isSlimeBlock(BlockState state) {
        Method m = hook(state, "isSlimeBlock", SLIME);
        if (m != null) return (Boolean) Mb26Forge.call(m, state.getBlock(), new Object[]{state});
        return state.getBlock() == Blocks.SLIME_BLOCK;
    }

    /** getFriction(level, pos, entity): Forge's default is the block's friction. */
    public static float friction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        Method m = hook(state, "getFriction", FRICTION);
        if (m != null) return (Float) Mb26Forge.call(m, state.getBlock(), new Object[]{state, level, pos, entity});
        return state.getBlock().getFriction();
    }

    /** collisionExtendsVertically: Forge's default is fences, walls and fence gates. */
    public static boolean collisionExtendsVertically(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        Method m = hook(state, "collisionExtendsVertically", VERTICAL);
        if (m != null) return (Boolean) Mb26Forge.call(m, state.getBlock(), new Object[]{state, level, pos, entity});
        return state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.getBlock() instanceof FenceGateBlock;
    }

    /**
     * Entity.isInvulnerableTo(source) of 1.20.1. On a server level, the living entity's own answer (which adds the
     * game rules and, since 1.21, enchantments granting immunity); elsewhere the base checks the old method made.
     */
    public static boolean invulnerableTo(Entity entity, DamageSource source) {
        if (entity instanceof LivingEntity living && entity.level() instanceof ServerLevel level) return living.isInvulnerableTo(level, source);
        return entity.isRemoved()
            || entity.isInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.isCreativePlayer()
            || source.is(DamageTypeTags.IS_FIRE) && entity.fireImmune()
            || source.is(DamageTypeTags.IS_FALL) && entity.getType().builtInRegistryHolder().is(EntityTypeTags.FALL_DAMAGE_IMMUNE);
    }
}
