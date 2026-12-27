package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's EntityTeleportEvent.EnderEntity for an enderman (the copy for 26.4, whose randomTeleport takes the blocks not to land on): before it teleports to a place it found; cancelling fails the teleport. */
@Mixin(Enderman.class)
abstract class ForgeEndermanTeleportMixin {
    @WrapOperation(method = "teleport(DDD)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Enderman;randomTeleport(DDDZLnet/minecraft/tags/TagKey;)Z"))
    private boolean universalcraft$enderTeleport(Enderman self, double x, double y, double z, boolean particles, TagKey<Block> notOnto, Operation<Boolean> original) {
        EntityTeleportEvent.EnderEntity event = ForgeEventFactory.onEnderTeleport(self, x, y, z);
        if (event.isCanceled()) return false;
        return original.call(self, event.getTargetX(), event.getTargetY(), event.getTargetZ(), particles, notOnto);
    }
}
