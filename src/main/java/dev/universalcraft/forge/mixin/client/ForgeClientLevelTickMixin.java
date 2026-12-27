package dev.universalcraft.forge.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Forge's LevelTickEvent for the client's level, around its tick. */
@Mixin(ClientLevel.class)
abstract class ForgeClientLevelTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$startTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.LevelTickEvent(LogicalSide.CLIENT, TickEvent.Phase.START, (ClientLevel) (Object) this, haveTime));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$endTick(BooleanSupplier haveTime, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.LevelTickEvent(LogicalSide.CLIENT, TickEvent.Phase.END, (ClientLevel) (Object) this, haveTime));
    }
}
