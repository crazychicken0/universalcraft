package net.minecraftforge.client.event;

import dev.universalcraft.shim.ClientColors;
import dev.universalcraft.shim.ClientItemColor;
import dev.universalcraft.shim.ClientItemColors;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Forge's colour handler registration, posted on each mod's bus as Forge posted it: Block when the game makes its block
 * colours, Item right after (ClientColorEventsMixin). Block colours go into the game's table; item colours, which the
 * game no longer has, to {@link ClientColors}.
 */
public abstract class RegisterColorHandlersEvent extends Event implements IModBusEvent {
    protected RegisterColorHandlersEvent() {
    }

    public static class Block extends RegisterColorHandlersEvent {
        private final BlockColors blockColors;

        public Block(BlockColors blockColors) {
            this.blockColors = blockColors;
        }

        public BlockColors getBlockColors() {
            return blockColors;
        }

        public void register(BlockColor color, net.minecraft.world.level.block.Block... blocks) {
            blockColors.register(color, blocks);
        }
    }

    public static class Item extends RegisterColorHandlersEvent {
        private final BlockColors blockColors;

        public Item(BlockColors blockColors) {
            this.blockColors = blockColors;
        }

        public ClientItemColors getItemColors() {
            return ClientColors.itemColors(null);
        }

        public BlockColors getBlockColors() {
            return blockColors;
        }

        public void register(ClientItemColor color, ItemLike... items) {
            ClientColors.registerItem(color, items);
        }
    }
}
