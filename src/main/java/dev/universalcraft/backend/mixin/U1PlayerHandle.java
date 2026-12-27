package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.UPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Player is a UPlayer handle. */
@Mixin(Player.class)
abstract class U1PlayerHandle implements UPlayer {
}
