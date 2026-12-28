package dev.universalcraft.backend;

import dev.universalcraft.api.UItemUse;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/** An item with a right-click handler, of a mod written for UniversalCraft. */
public final class NativeItem extends Item {
    private final String mod;
    private final Consumer<UItemUse> onUse;

    NativeItem(Item.Properties properties, String mod, Consumer<UItemUse> onUse) {
        super(properties);
        this.mod = mod;
        this.onUse = onUse;
    }

    /** A click on a block that had nothing of its own to do with it. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        return used(context.getLevel(), player, context.getItemInHand(), context.getClickedPos());
    }

    /**
     * A click in the air. In adventure mode the game comes here for a click on a block too, where an item may not
     * change blocks: the handler is told of no block, so that it cannot change one by accident.
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return used(level, player, player.getItemInHand(hand), null);
    }

    private InteractionResult used(Level level, Player player, ItemStack stack, BlockPos pos) {
        if (!level.isClientSide()) {
            String id = BuiltInRegistries.ITEM.getKey(this).toString();
            try {
                onUse.accept(new UItemUse((ULevel) (Object) level, (UPlayer) (Object) player, id,
                        pos == null ? null : (UPos) (Object) pos.immutable(), count -> stack.consume(count, player)));
            } catch (RuntimeException | Error e) {
                LoggerFactory.getLogger("UniversalCraft").error("Mod {} failed in its handler for using {}", mod, id, e);
                throw e;
            }
        }
        // The client answers the same, so that the hand swings.
        return InteractionResult.SUCCESS;
    }
}
