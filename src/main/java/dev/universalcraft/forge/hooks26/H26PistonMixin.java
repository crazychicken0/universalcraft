package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's PistonStructureResolver, which asked the blocks isStickyBlock and canStickTo; only for blocks overriding them. */
@Mixin(PistonStructureResolver.class)
abstract class H26PistonMixin {
    @Inject(method = "isSticky", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$forgeSticky(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (H26Hooks.stickyOverridden(state)) cir.setReturnValue(H26Hooks.sticky(state));
    }

    @Inject(method = "canStickToEachOther", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$forgeStick(BlockState a, BlockState b, CallbackInfoReturnable<Boolean> cir) {
        if (H26Hooks.stickyOverridden(a) || H26Hooks.stickyOverridden(b)) cir.setReturnValue(H26Hooks.stick(a, b));
    }
}
