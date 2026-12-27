package dev.universalcraft.shim;

import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** tinkers20 (26.4 only). Rules: tinkers20-26.rules. */
public final class T20Shims26 {
    private T20Shims26() {
    }

    /** The location of an old interact call: it had none. */
    public static net.minecraft.world.phys.Vec3 location(net.minecraft.world.entity.player.Player player) {
        return net.minecraft.world.phys.Vec3.ZERO;
    }

    /** Old interact did nothing on an armor stand, which took interactAt. */
    public static net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.Entity entity,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (entity instanceof net.minecraft.world.entity.decoration.ArmorStand) return net.minecraft.world.InteractionResult.PASS;
        return entity.interact(player, hand, net.minecraft.world.phys.Vec3.ZERO);
    }

    /** Old interactAt did nothing except on an armor stand. */
    public static net.minecraft.world.InteractionResult interactAt(net.minecraft.world.entity.Entity entity,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.Vec3 location, net.minecraft.world.InteractionHand hand) {
        if (!(entity instanceof net.minecraft.world.entity.decoration.ArmorStand)) return net.minecraft.world.InteractionResult.PASS;
        return entity.interact(player, hand, location);
    }

    /** FireworkStarRecipe.SHAPE_BY_ITEM, with vanilla 1.20.1's entries for mods that read it. */
    private static final java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.component.FireworkExplosion.Shape> SHAPES =
            new java.util.HashMap<>(java.util.Map.of(
                    net.minecraft.world.item.Items.FIRE_CHARGE, net.minecraft.world.item.component.FireworkExplosion.Shape.LARGE_BALL,
                    net.minecraft.world.item.Items.FEATHER, net.minecraft.world.item.component.FireworkExplosion.Shape.BURST,
                    net.minecraft.world.item.Items.GOLD_NUGGET, net.minecraft.world.item.component.FireworkExplosion.Shape.STAR,
                    net.minecraft.world.item.Items.SKELETON_SKULL, net.minecraft.world.item.component.FireworkExplosion.Shape.CREEPER));

    static {
        for (net.minecraft.world.item.Item head : new net.minecraft.world.item.Item[] {net.minecraft.world.item.Items.WITHER_SKELETON_SKULL,
                net.minecraft.world.item.Items.CREEPER_HEAD, net.minecraft.world.item.Items.PLAYER_HEAD, net.minecraft.world.item.Items.DRAGON_HEAD,
                net.minecraft.world.item.Items.ZOMBIE_HEAD, net.minecraft.world.item.Items.PIGLIN_HEAD}) {
            SHAPES.put(head, net.minecraft.world.item.component.FireworkExplosion.Shape.CREEPER);
        }
    }

    public static java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.component.FireworkExplosion.Shape> fireworkShapes() {
        return SHAPES;
    }

    public static void itemUsedOnLocation(ItemUsedOnLocationTrigger trigger, ServerPlayer player, BlockPos pos, ItemStack stack) {
        trigger.trigger(player, pos, stack);
    }
}
