package dev.universalcraft.forge.mixin40;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.T40BeaconHook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * tinkers40: a block that colours a beacon beam through Forge's hook. For such a block the beacon is shown a beam block
 * of the game's own in its place, whose colour is the hook's.
 */
@Mixin(BeaconBlockEntity.class)
public abstract class T40BeaconMixin {
    @Unique
    private static final ThreadLocal<Integer> universalcraft$colour = new ThreadLocal<>();

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private static Block universalcraft$beamBlock(BlockState state, Operation<Block> original,
            @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos beacon, @Local(ordinal = 1) BlockPos at) {
        Block block = original.call(state);
        universalcraft$colour.remove();
        float[] colour = ((T40BeaconHook) block).universalcraft$getBeaconColorMultiplier(state, level, at, beacon);
        if (colour == null || colour.length < 3) return block;
        universalcraft$colour.set(ARGB.colorFromFloat(1.0F, colour[0], colour[1], colour[2]));
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("white_stained_glass"));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BeaconBeamBlock;getColor()I"))
    private static int universalcraft$beamColour(BeaconBeamBlock block, Operation<Integer> original) {
        Integer colour = universalcraft$colour.get();
        return colour != null ? colour : original.call(block);
    }
}
