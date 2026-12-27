package dev.universalcraft.forge.mixin11;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

/** The game's spawn placements, for Forge's SpawnPlacementRegisterEvent (dev.universalcraft.forge.Tinkers11Events). */
@Mixin(SpawnPlacements.class)
public interface T11SpawnPlacementsAccess {
    @Accessor("DATA_BY_TYPE")
    static Map<EntityType<?>, SpawnPlacements.Data> universalcraft$data() {
        throw new AssertionError();
    }

    @Invoker("register")
    static <T extends Mob> void universalcraft$register(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap,
                                                        SpawnPlacements.SpawnPredicate<T> predicate) {
        throw new AssertionError();
    }
}
