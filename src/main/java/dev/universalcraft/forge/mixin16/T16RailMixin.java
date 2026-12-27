package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BaseRailBlock.onMinecartPass, a no-op by default; converted mods' rails override it (T16MinecartMixin asks it). */
@Mixin(BaseRailBlock.class)
abstract class T16RailMixin implements T16Hooks.RailHooks {
    @Override
    public void onMinecartPass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
    }
}
