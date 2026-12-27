package dev.universalcraft.client.mixin;

import dev.universalcraft.forge.ForgeMods;
import net.minecraft.client.color.block.BlockColors;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge posted RegisterColorHandlersEvent.Block when the game made its block colours (BlockColors.createDefault), and
 * .Item when it made its item colours right after from them. The game makes no item colours any more, so both are
 * posted here, with the block colours just made.
 */
@Mixin(BlockColors.class)
abstract class ClientColorEventsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void universalcraft$postColorEvents(CallbackInfoReturnable<BlockColors> info) {
        BlockColors colors = info.getReturnValue();
        ForgeMods.post(mod -> new RegisterColorHandlersEvent.Block(colors));
        ForgeMods.post(mod -> new RegisterColorHandlersEvent.Item(colors));
    }
}
