package dev.universalcraft.client27.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Forge's ForgeHooksClient.getFieldOfViewModifier: the modifier the player's method computed goes through
 * ComputeFovModifierEvent before the game scales it by the FOV effects option (Mth.lerp(scale, 1, modifier)).
 */
@Mixin(AbstractClientPlayer.class)
public abstract class Client27FovMixin {
    @ModifyArg(method = "getFieldOfViewModifier", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"), index = 2)
    private float universalcraft$computeFov(float modifier) {
        ComputeFovModifierEvent event = new ComputeFovModifierEvent((AbstractClientPlayer) (Object) this, modifier);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getNewFovModifier();
    }
}
