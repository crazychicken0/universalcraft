package net.minecraftforge.event.level;

import dev.universalcraft.shim.T7Explosions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

import java.util.ArrayList;
import java.util.List;

/** Forge's explosion events, posted by ForgeEventFactory (UniversalCraft's T7ExplosionMixin posts them for the game's own). */
public class ExplosionEvent extends Event {
    private final Level level;
    private final Explosion explosion;

    public ExplosionEvent(Level level, Explosion explosion) {
        this.level = level;
        this.explosion = explosion;
    }

    public Level getLevel() {
        return level;
    }

    public Explosion getExplosion() {
        return explosion;
    }

    /** Before the explosion; cancelling stops it. */
    @Cancelable
    public static class Start extends ExplosionEvent {
        public Start(Level level, Explosion explosion) {
            super(level, explosion);
        }
    }

    /** After the blocks and entities are found, before they are hit; both lists may be changed. */
    public static class Detonate extends ExplosionEvent {
        private final List<Entity> entityList;
        private final List<BlockPos> blocks;

        public Detonate(Level level, Explosion explosion, List<Entity> entityList) {
            this(level, explosion, entityList, explosion instanceof T7Explosions.Old old ? old.universalcraft$toBlow() : new ArrayList<>());
        }

        public Detonate(Level level, Explosion explosion, List<Entity> entityList, List<BlockPos> blocks) {
            super(level, explosion);
            this.entityList = entityList;
            this.blocks = blocks;
        }

        public List<BlockPos> getAffectedBlocks() {
            return blocks;
        }

        public List<Entity> getAffectedEntities() {
            return entityList;
        }
    }
}
