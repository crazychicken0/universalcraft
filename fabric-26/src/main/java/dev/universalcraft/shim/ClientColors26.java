package dev.universalcraft.shim;

import dev.universalcraft.models.ClientModels26;
import dev.universalcraft.render.mixin.client.BlockColorsAccess;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.AbstractList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Old block colours on 26.4 (rules in client26-26.rules). 26.4 keeps, per block, a list of tint sources indexed by tint
 * index; an old BlockColor answered for any index. So a block's old colour becomes a list holding one source per tint
 * index its models use (the list's length is worked out from the models loaded at the time), each asking the old
 * colour with its index: with the level and position in the world, without them otherwise, as the old game asked.
 */
public final class ClientColors26 {
    private ClientColors26() {}

    /** BlockColors.register(color, blocks) and RegisterColorHandlersEvent.Block.register. */
    public static void registerBlock(BlockColors colors, ClientBlockColor color, Block... blocks) {
        for (Block block : blocks) colors.register(new Tints(color, block), block);
    }

    /** BlockColors.getColor(state, level, pos, tintIndex): -1 where the block has no colour for the index. */
    public static int blockColor(BlockColors colors, BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex) {
        BlockTintSource source = colors.getTintSource(state, tintIndex);
        if (source == null) return -1;
        return level == null || pos == null ? source.color(state) : source.colorInWorld(state, level, pos);
    }

    /** Old accessor mixins look up a color before replacing it with a wrapper. Capture the current sources. */
    public static Map<Block, ClientBlockColor> blockColors(BlockColors colors) {
        Map<Block, ClientBlockColor> legacy = new HashMap<>();
        ((BlockColorsAccess) colors).universalcraft$tintSources().forEach((block, sources) ->
                legacy.put(block, legacyColor(sources)));
        return Map.copyOf(legacy);
    }

    static ClientBlockColor legacyColor(List<BlockTintSource> sources) {
        if (sources instanceof Tints tints) return tints.color;
        return (state, level, pos, index) -> {
            if (index < 0 || index >= sources.size()) return -1;
            BlockTintSource source = sources.get(index);
            return level == null || pos == null ? source.color(state) : source.colorInWorld(state, level, pos);
        };
    }

    /** The tint sources of one old block colour, as many as the block's models have tint indices. */
    static final class Tints extends AbstractList<BlockTintSource> {
        private final ClientBlockColor color;
        private final Block block;
        private volatile Object counted;
        private volatile int size;

        Tints(ClientBlockColor color, Block block) {
            this.color = color;
            this.block = block;
        }

        @Override
        public BlockTintSource get(int index) {
            if (index < 0 || index >= size()) throw new IndexOutOfBoundsException(index);
            return new Source(color, index, block);
        }

        @Override
        public int size() {
            Object models = ClientModels26.blockModelSet();
            // start34: the first load asks for the block's colouring properties before there are models to count in.
            if (models == null) return 1;
            if (models != counted) {
                size = ClientModels26.tintCount(block);
                counted = models;
            }
            return size;
        }
    }

    record Source(ClientBlockColor color, int index, Block block) implements BlockTintSource {
        /** An old colour may look at any property of the state, and does not say which. */
        @Override
        public java.util.Set<net.minecraft.world.level.block.state.properties.Property<?>> relevantProperties() {
            return java.util.Set.copyOf(block.getStateDefinition().getProperties());
        }

        @Override
        public int color(BlockState state) {
            return color.getColor(state, null, null, index);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return color.getColor(state, level, pos, index);
        }
    }
}
