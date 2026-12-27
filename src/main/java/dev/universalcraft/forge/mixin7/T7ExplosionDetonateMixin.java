package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ExplosionEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's ExplosionEvent.Detonate for the game's explosions: once the blocks and the entities are found, before any
 * is hit. Listeners may change both lists, which the explosion then uses.
 */
@Mixin(ServerExplosion.class)
abstract class T7ExplosionDetonateMixin {
    @Unique private List<BlockPos> universalcraft$blocks;

    @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
    private List<BlockPos> universalcraft$keepBlocks(ServerExplosion self, Operation<List<BlockPos>> original) {
        universalcraft$blocks = new ArrayList<>(original.call(self));
        return universalcraft$blocks;
    }

    @WrapOperation(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> universalcraft$detonate(ServerLevel level, Entity source, AABB box, Operation<List<Entity>> original) {
        List<Entity> entities = new ArrayList<>(original.call(level, source, box));
        List<BlockPos> blocks = universalcraft$blocks != null ? universalcraft$blocks : new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Detonate(level, (ServerExplosion) (Object) this, entities, blocks));
        return entities;
    }
}