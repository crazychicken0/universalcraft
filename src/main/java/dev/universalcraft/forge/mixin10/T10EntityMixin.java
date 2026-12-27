package dev.universalcraft.forge.mixin10;

import dev.universalcraft.forge.T10Living;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

/**
 * Forge's Entity.captureDrops: while an entity captures its drops, the item entities spawnAtLocation makes go to the
 * capture instead of the level (LivingEntity.dropAllDeathLoot, for LivingDropsEvent).
 */
@Mixin(Entity.class)
abstract class T10EntityMixin implements T10Living.Drops {
    @Unique private Collection<ItemEntity> universalcraft$captured;

    @Override
    public Collection<ItemEntity> universalcraft$captureDrops() {
        return universalcraft$captured;
    }

    @Override
    public Collection<ItemEntity> universalcraft$captureDrops(Collection<ItemEntity> value) {
        Collection<ItemEntity> old = universalcraft$captured;
        universalcraft$captured = value;
        return old;
    }

    @Redirect(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean universalcraft$capture(ServerLevel level, Entity entity) {
        if (universalcraft$captured != null && entity instanceof ItemEntity item) return universalcraft$captured.add(item) || true;
        return level.addFreshEntity(entity);
    }
}