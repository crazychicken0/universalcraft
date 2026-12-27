package dev.universalcraft.forge.mixin20;

import dev.universalcraft.shim.T20Brewing;
import dev.universalcraft.shim.T20Vanilla;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mods' brewing recipes in the brewing stand (26.4). Vanilla's recipes win. */
@Mixin(BrewingStandBlockEntity.class)
public class T20BrewingMixin {
    /** The mods' results for the brew in progress; brewing runs on the server thread only. */
    @Unique
    private static final ItemStack[] universalcraft$brewed = new ItemStack[3];

    @Inject(method = "isBrewable", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$isBrewable(ServerLevel level, BrewingStandBlockEntity stand, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        ItemStack ingredient = stand.getItem(3);
        for (int i = 0; i < 3; i++) {
            if (!T20Brewing.output(stand.getItem(i), ingredient).isEmpty()) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method = "doBrew", at = @At("HEAD"))
    private static void universalcraft$before(ServerLevel level, BlockPos pos, BrewingStandBlockEntity stand, CallbackInfo ci) {
        ItemStack ingredient = stand.getItem(3);
        for (int i = 0; i < 3; i++) {
            ItemStack input = stand.getItem(i);
            ItemStack output = T20Brewing.output(input, ingredient);
            universalcraft$brewed[i] = output.isEmpty() || !T20Vanilla.output(input, ingredient).isEmpty() ? null : output;
        }
    }

    @Inject(method = "doBrew", at = @At("TAIL"))
    private static void universalcraft$after(ServerLevel level, BlockPos pos, BrewingStandBlockEntity stand, CallbackInfo ci) {
        for (int i = 0; i < 3; i++) {
            if (universalcraft$brewed[i] != null) stand.setItem(i, universalcraft$brewed[i]);
            universalcraft$brewed[i] = null;
        }
    }
}
