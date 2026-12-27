package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Set;
import net.minecraft.server.commands.SpreadPlayersCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's EntityTeleportEvent.SpreadPlayersCommand: before /spreadplayers moves each entity; cancelling leaves it. */
@Mixin(SpreadPlayersCommand.class)
abstract class ForgeSpreadPlayersMixin {
    @WrapOperation(method = "setPlayerPositions", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFZ)Z"))
    private static boolean universalcraft$spreadPlayers(Entity entity, ServerLevel level, double x, double y, double z, Set<Relative> relatives,
                                                        float yRot, float xRot, boolean resetCamera, Operation<Boolean> original) {
        EntityTeleportEvent.SpreadPlayersCommand event = ForgeEventFactory.onEntityTeleportSpreadPlayersCommand(entity, x, y, z);
        if (event.isCanceled()) return false;
        return original.call(entity, level, event.getTargetX(), event.getTargetY(), event.getTargetZ(), relatives, yRot, xRot, resetCamera);
    }
}
