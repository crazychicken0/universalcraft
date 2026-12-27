package dev.universalcraft.forge.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Forge's LevelTickEvent for server levels, around each level's tick. */
@Mixin(ServerLevel.class)
abstract class ForgeLevelTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$startTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.LevelTickEvent(LogicalSide.SERVER, TickEvent.Phase.START, (ServerLevel) (Object) this, haveTime));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$endTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.LevelTickEvent(LogicalSide.SERVER, TickEvent.Phase.END, (ServerLevel) (Object) this, haveTime));
    }
}
