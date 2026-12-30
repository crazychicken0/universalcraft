package dev.universalcraft.legacy;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** The game's item of one 1.12.2 item. */
public class PeerItem extends net.minecraft.world.item.Item implements ItemPeer {
    private final Item old;

    PeerItem(Item old, Properties properties) {
        super(properties);
        this.old = old;
    }

    @Override
    public Item old() {
        return old;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(old.func_77667_c(stack) + ".name");
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        try {
            return old.func_77659_a(world, player, hand).type;
        } catch (LinkageError e) {
            Legacy.linkageError("item " + old.getRegistryName() + " (" + old.getClass().getName() + ")", e);
            return InteractionResult.FAIL;
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        try {
            var hit = c.getClickLocation();
            var pos = c.getClickedPos();
            return old.func_180614_a(c.getPlayer(), c.getLevel(), pos, c.getHand(), c.getClickedFace(), (float) (hit.x - pos.getX()),
                    (float) (hit.y - pos.getY()), (float) (hit.z - pos.getZ()));
        } catch (LinkageError e) {
            Legacy.linkageError("item " + old.getRegistryName() + " (" + old.getClass().getName() + ")", e);
            return InteractionResult.FAIL;
        }
    }
}
