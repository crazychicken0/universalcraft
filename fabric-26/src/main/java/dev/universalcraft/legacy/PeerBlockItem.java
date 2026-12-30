package dev.universalcraft.legacy;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** The item of a mod's ItemBlock: placing goes through the block, which gets the stack's metadata. */
public class PeerBlockItem extends BlockItem implements ItemPeer {
    private final Item old;

    PeerBlockItem(ItemBlock old, Properties properties) {
        super(old.field_150939_a.peer, properties);
        this.old = old;
    }

    @Override
    public Item old() {
        return old;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Legacy.guard("item " + old.getRegistryName() + " (" + old.getClass().getName() + ") getName", super.getName(stack), () -> {
            String own = old.unlocalizedName.isEmpty() ? ((ItemBlock) old).field_150939_a.func_149739_a() : old.func_77667_c(stack);
            return Component.translatable(own + ".name");
        });
    }
}
