package net.neoforged.neoforge.model.data;

import dev.universalcraft.render.ext.NeoBlockEntity;
import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * NeoForge's model data of a client level's block entities, from its signatures. NeoForge kept a cache that block
 * entities refreshed with {@link #requestRefresh}; this asks each block entity for its data when asked, so the answer
 * is always what a refreshed cache would hold, and requesting a refresh has nothing left to do.
 */
public class ModelDataManager {
    public static final Long2ObjectFunction<ModelData> EMPTY_SNAPSHOT = pos -> ModelData.EMPTY;

    private final Level level;

    public ModelDataManager(Level level) {
        this.level = level;
    }

    public void requestRefresh(BlockEntity blockEntity) {
    }

    /** The data of every block entity in the section that has any, by packed position. */
    public Long2ObjectMap<ModelData> getAt(SectionPos section) {
        if (!level.hasChunk(section.x(), section.z())) return Long2ObjectMaps.emptyMap();
        LevelChunk chunk = level.getChunk(section.x(), section.z());
        Long2ObjectMap<ModelData> out = new Long2ObjectOpenHashMap<>();
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            BlockPos pos = be.getBlockPos();
            if (SectionPos.blockToSectionCoord(pos.getY()) != section.y()) continue;
            ModelData data = ((NeoBlockEntity) be).getModelData();
            if (data != null && data != ModelData.EMPTY) out.put(pos.asLong(), data);
        }
        return out;
    }

    public ModelData getAt(BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        ModelData data = be == null ? null : ((NeoBlockEntity) be).getModelData();
        return data == null ? ModelData.EMPTY : data;
    }

    /** The data of the sections from (minX, minY, minZ) to (maxX, maxY, maxZ), section coordinates, as taken now. */
    public Long2ObjectFunction<ModelData> snapshotSectionRegion(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        Long2ObjectMap<ModelData> all = new Long2ObjectOpenHashMap<>();
        for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) all.putAll(getAt(SectionPos.of(x, y, z)));
        if (all.isEmpty()) return EMPTY_SNAPSHOT;
        all.defaultReturnValue(ModelData.EMPTY);
        return all;
    }
}