package net.minecraftforge.event.entity.living;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/** Forge's events about a mob being spawned. Only FinalizeSpawn is posted (tinkers11). */
public abstract class MobSpawnEvent extends EntityEvent {
    private final ServerLevelAccessor level;
    private final double x, y, z;

    protected MobSpawnEvent(Mob mob, ServerLevelAccessor level, double x, double y, double z) {
        super(mob);
        this.level = level;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public Mob getEntity() {
        return (Mob) super.getEntity();
    }

    public ServerLevelAccessor getLevel() { return level; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }

    /**
     * Posted on the Forge bus where the game is about to call Mob.finalizeSpawn on a mob it spawns: the call sites
     * Forge's coremod (and NeoForge's finalize_spawn_targets) redirect, plus the spawners (forge.mixin11). Listeners may
     * change the difficulty and group data passed on; cancelling skips finalizeSpawn, and the caller gets null group
     * data, as in Forge. The game no longer passes an NBT tag to finalizeSpawn, so {@link #getSpawnTag} is always null
     * (a spawn egg's or summon command's data is applied by the game separately).
     */
    @Cancelable
    public static class FinalizeSpawn extends MobSpawnEvent {
        private DifficultyInstance difficulty;
        private final EntitySpawnReason spawnType;
        private SpawnGroupData spawnData;
        private final CompoundTag spawnTag;

        public FinalizeSpawn(Mob mob, ServerLevelAccessor level, double x, double y, double z, DifficultyInstance difficulty,
                             EntitySpawnReason spawnType, SpawnGroupData spawnData, CompoundTag spawnTag) {
            super(mob, level, x, y, z);
            this.difficulty = difficulty;
            this.spawnType = spawnType;
            this.spawnData = spawnData;
            this.spawnTag = spawnTag;
        }

        public DifficultyInstance getDifficulty() { return difficulty; }
        public void setDifficulty(DifficultyInstance difficulty) { this.difficulty = difficulty; }
        public EntitySpawnReason getSpawnType() { return spawnType; }
        public SpawnGroupData getSpawnData() { return spawnData; }
        public void setSpawnData(SpawnGroupData spawnData) { this.spawnData = spawnData; }
        public CompoundTag getSpawnTag() { return spawnTag; }
    }
}
