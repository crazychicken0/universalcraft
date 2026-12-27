package net.minecraftforge.event.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Forge's mod-bus event for spawn placements: a type without one gets it (placement type and heightmap required);
 * a type that has one gets the predicate OR-ed or AND-ed with it, or replaced (REPLACE may also change the placement
 * type and heightmap). The old SpawnPlacements.Type enum is the game's SpawnPlacementType now (rule in
 * tinkers11.rules). Applied to the game's SpawnPlacements after every mod has seen it (Tinkers11Events).
 */
public class SpawnPlacementRegisterEvent extends Event implements IModBusEvent {
    private final Map<EntityType<?>, Merged<?>> map;

    public SpawnPlacementRegisterEvent(Map<EntityType<?>, Merged<?>> map) {
        this.map = map;
    }

    @SuppressWarnings("unchecked")
    public <T extends Entity> void register(EntityType<T> entityType, SpawnPlacementType placementType, Heightmap.Types heightmap,
                                            SpawnPlacements.SpawnPredicate<T> predicate, Operation operation) {
        Merged<T> merged = (Merged<T>) map.get(entityType);
        if (merged == null) {
            if (placementType == null) throw new NullPointerException("Registering a new spawn predicate requires a placement type: " + BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
            if (heightmap == null) throw new NullPointerException("Registering a new spawn predicate requires a heightmap type: " + BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
            map.put(entityType, new Merged<>(predicate, placementType, heightmap, true));
            return;
        }
        if (operation != Operation.REPLACE && (placementType != null || heightmap != null)) {
            throw new IllegalStateException("A placement type or heightmap may only be given with REPLACE: " + BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
        }
        switch (operation) {
            case OR -> merged.or.add(predicate);
            case AND -> merged.and.add(predicate);
            case REPLACE -> {
                merged.replacement = predicate;
                if (placementType != null) merged.placement = placementType;
                if (heightmap != null) merged.heightmap = heightmap;
            }
        }
    }

    public enum Operation {
        AND,
        OR,
        REPLACE
    }

    /** One type's placement: the first predicate, then what mods OR-ed, AND-ed or replaced. */
    public static final class Merged<T extends Entity> {
        private final SpawnPlacements.SpawnPredicate<T> original;
        private final List<SpawnPlacements.SpawnPredicate<T>> or = new ArrayList<>(), and = new ArrayList<>();
        private SpawnPlacements.SpawnPredicate<T> replacement;
        private SpawnPlacementType placement;
        private Heightmap.Types heightmap;
        /** Whether a mod gave this type its first placement (else it came from the game). */
        public final boolean added;

        public Merged(SpawnPlacements.SpawnPredicate<T> original, SpawnPlacementType placement, Heightmap.Types heightmap, boolean added) {
            this.original = original;
            this.placement = placement;
            this.heightmap = heightmap;
            this.added = added;
        }

        public SpawnPlacementType placement() { return placement; }
        public Heightmap.Types heightmap() { return heightmap; }

        /** Whether anything changed what the game had. */
        public boolean changed() {
            return added || replacement != null || !or.isEmpty() || !and.isEmpty();
        }

        public SpawnPlacements.SpawnPredicate<T> build() {
            if (replacement != null) return replacement;
            List<SpawnPlacements.SpawnPredicate<T>> ors = List.copyOf(or), ands = List.copyOf(and);
            SpawnPlacements.SpawnPredicate<T> first = original;
            return (type, level, reason, pos, random) -> {
                boolean ok = first.test(type, level, reason, pos, random);
                for (int i = 0; !ok && i < ors.size(); i++) ok = ors.get(i).test(type, level, reason, pos, random);
                for (int i = 0; ok && i < ands.size(); i++) ok = ands.get(i).test(type, level, reason, pos, random);
                return ok;
            };
        }
    }
}
