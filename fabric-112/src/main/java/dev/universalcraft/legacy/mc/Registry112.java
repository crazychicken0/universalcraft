package dev.universalcraft.legacy.mc;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Identifier;

/**
 * Stands in for Registry. 1.12.2 keeps blocks in Block.REGISTRY under numeric ids, and their states in
 * Block.BLOCK_STATES under (id << 4 | metadata); vanilla fills both once, in Block.setup(). Registering here does
 * the same for one block, taking the next free id. Ids are given in registration order and vanilla 1.12.2 saves
 * worlds with numeric ids, so a world stays valid only while the same mods register in the same order (Legacy
 * Fabric API's registry sync would remove that limit; it is not used yet). Registries other than blocks refuse.
 */
public final class Registry112 {
    public final Key112 key;

    Registry112(Key112 key) {
        this.key = key;
    }

    public static Object register(Registry112 registry, Key112 key, Object value) {
        return register(registry, key.id, value);
    }

    public static Object register(Registry112 registry, Identifier id, Object value) {
        if (registry == Registries112.BLOCK) {
            Block block = (Block) value;
            int raw = 0;
            for (Block b : Block.REGISTRY) raw = Math.max(raw, Block.REGISTRY.getRawId(b));
            raw++;
            if (raw >= 4096) throw new IllegalStateException("1.12.2 has room for 4096 block ids; " + id + " does not fit");
            if (Block.REGISTRY.containsKey(id)) throw new IllegalStateException("Block " + id + " is already registered");
            Block.REGISTRY.add(raw, id, block);
            for (BlockState state : block.getStateManager().getBlockStates()) {
                Block.BLOCK_STATES.set(state, raw << 4 | block.getData(state));
            }
            block.setTranslationKey(id.getNamespace() + "." + id.getPath());
            UniversalCraftLog.registered("block", id, raw);
            return value;
        }
        throw new UnsupportedOperationException("UniversalCraft cannot register into " + registry.key.id + " on 1.12.2 yet (" + id + ")");
    }
}