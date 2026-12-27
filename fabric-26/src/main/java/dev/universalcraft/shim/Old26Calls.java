package dev.universalcraft.shim;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Game methods that 26.4 changed in shape, for mods built against the old ones (rules in tinkers5-26.rules). */
public final class Old26Calls {
    private Old26Calls() { }

    /**
     * Player.drop(stack, keepThrower): in front of the player, the thrower kept if asked. The old method swung the main
     * hand for those watching but not for the player, whose client had already swung: Prediction.PREDICTED here.
     */
    public static ItemEntity drop(Player player, ItemStack stack, boolean keepThrower) {
        return player.drop(stack, keepThrower, Prediction.PREDICTED);
    }

    /**
     * ServerPlayer.drop(stack, randomly, keepThrower). 26.4 kept the random spread only in createItemStackToDrop, so
     * for that case this does what drop does around it: the swing, the entity, and the stats when the thrower is kept.
     */
    public static ItemEntity serverDrop(ServerPlayer player, ItemStack stack, boolean randomly, boolean keepThrower) {
        if (!randomly) return player.drop(stack, keepThrower, Prediction.PREDICTED);
        if (stack.isEmpty()) return null;
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        if (player.level().isClientSide()) return null;
        int count = stack.getCount();
        ItemEntity entity = player.createItemStackToDrop(stack, true, keepThrower);
        if (entity != null) player.level().addFreshEntity(entity);
        if (keepThrower) {
            ItemStack dropped = entity != null ? entity.getItem() : ItemStack.EMPTY;
            if (!dropped.isEmpty()) {
                player.awardStat(Stats.ITEM_DROPPED.get(dropped.getItem()), count);
                player.awardStat(Stats.DROP);
            }
        }
        return entity;
    }

    /** LivingEntity.swing(hand): seen by those watching, not sent back to the entity itself; the item's own swing. */
    public static void swing(LivingEntity player, InteractionHand hand) {
        player.swing(hand, player.getItemInHand(hand).getInteractAnimation(), false);
    }

    /** LivingEntity.swing(hand, toSelf). */
    public static void swingTo(LivingEntity player, InteractionHand hand, boolean toSelf) {
        player.swing(hand, player.getItemInHand(hand).getInteractAnimation(), toSelf);
    }

    /** Properties.isViewBlocking: 26.4's test also gets the box being looked through, which the old one never saw. */
    public static BlockBehaviour.Properties isViewBlocking(BlockBehaviour.Properties properties, BlockBehaviour.StatePredicate test) {
        return properties.isViewBlocking((state, level, pos, box) -> test.test(state, level, pos));
    }
}
