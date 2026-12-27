package dev.universalcraft.forge.mixin5;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.LookAt;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's EntityTeleportEvent.TeleportCommand: before /tp moves each entity; cancelling skips it. */
@Mixin(TeleportCommand.class)
abstract class ForgeTeleportCommandMixin {
    @WrapMethod(method = "performTeleport")
    private static void universalcraft$teleportCommand(CommandSourceStack source, Entity entity, ServerLevel level, double x, double y, double z,
                                                       Set<Relative> relatives, float yRot, float xRot, LookAt lookAt, Operation<Void> original) throws CommandSyntaxException {
        EntityTeleportEvent.TeleportCommand event = ForgeEventFactory.onEntityTeleportCommand(entity, x, y, z);
        if (event.isCanceled()) return;
        original.call(source, entity, level, event.getTargetX(), event.getTargetY(), event.getTargetZ(), relatives, yRot, xRot, lookAt);
    }
}
