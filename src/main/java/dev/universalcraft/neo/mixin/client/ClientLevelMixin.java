package dev.universalcraft.neo.mixin.client;

import dev.universalcraft.neo.NeoHooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$tickPre(BooleanSupplier hasTime, CallbackInfo info) {
        NeoHooks.post(LevelTickEvent.Pre.class, () -> new LevelTickEvent.Pre(hasTime, (Level) (Object) this));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$tickPost(BooleanSupplier hasTime, CallbackInfo info) {
        NeoHooks.post(LevelTickEvent.Post.class, () -> new LevelTickEvent.Post(hasTime, (Level) (Object) this));
    }
}
