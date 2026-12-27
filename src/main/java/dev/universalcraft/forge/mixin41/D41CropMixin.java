package dev.universalcraft.forge.mixin41;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.D41Soil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's CropBlock.getGrowthSpeed asks a mod's soil (D41Soil). */
@Mixin(CropBlock.class)
abstract class D41CropMixin {
    @WrapOperation(method = "getGrowthSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;offset(III)Lnet/minecraft/core/BlockPos;"))
    private static BlockPos universalcraft$where(BlockPos from, int x, int y, int z, Operation<BlockPos> original) {
        BlockPos at = original.call(from, x, y, z);
        D41Soil.AT.set(at);
        return at;
    }

    @WrapOperation(method = "getGrowthSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z", ordinal = 0))
    private static boolean universalcraft$sustains(BlockState soil, Block farmland, Operation<Boolean> original, Block crop, BlockGetter level, BlockPos pos) {
        return D41Soil.decides(soil) ? D41Soil.sustains(soil, crop, level) : original.call(soil, farmland);
    }

    @WrapOperation(method = "getGrowthSpeed", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"))
    private static Comparable<?> universalcraft$fertile(BlockState soil, Property<?> moisture, Operation<Comparable<?>> original, Block crop, BlockGetter level, BlockPos pos) {
        return D41Soil.decides(soil) ? Integer.valueOf(D41Soil.fertile(soil, level) ? 1 : 0) : original.call(soil, moisture);
    }
}