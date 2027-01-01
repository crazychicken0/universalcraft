package net.minecraftforge.client.event;

import dev.universalcraft.shim.ClientBlockColor;
import dev.universalcraft.shim.ClientColors;
import dev.universalcraft.shim.ClientColors26;
import dev.universalcraft.shim.ClientItemColor;
import dev.universalcraft.shim.ClientItemColors;
import dev.universalcraft.shim.N21BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * The copy for 26.4, where BlockColor is gone too: block colours become the game's tint sources
 * ({@link ClientColors26}). See the 1.21.10 copy.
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

        public void register(ClientBlockColor color, net.minecraft.world.level.block.Block... blocks) {
            ClientColors26.registerBlock(blockColors, color, blocks);
        }

        public void register(N21BlockColor color, net.minecraft.world.level.block.Block... blocks) {
            ClientColors26.registerNeoBlock(blockColors, color, blocks);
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
