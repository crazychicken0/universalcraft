package net.minecraftforge.registries;

import net.minecraft.core.IdMapper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** tinkers17: the part of Forge 1.20.1's GameData that mods call. */
public final class GameData {
    private GameData() {
    }

    /** Forge: the block state id map, which is the game's Block.BLOCK_STATE_REGISTRY (Block.getId reads it too). */
    public static IdMapper<BlockState> getBlockStateIDMap() {
        return Block.BLOCK_STATE_REGISTRY;
    }
}
