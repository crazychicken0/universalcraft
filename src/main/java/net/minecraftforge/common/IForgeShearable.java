package net.minecraftforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's IForgeShearable. The game's shearable mobs get it from T23ShearableMixin: they drop their things
 * themselves when sheared, so the list they hand back is empty, and the fortune level changes nothing for them
 * (as in vanilla, where it does not for mobs).
 */
public interface IForgeShearable {
    default boolean isShearable(ItemStack item, Level level, BlockPos pos) {
        return !(this instanceof Shearable s) || s.readyForShearing();
    }

    default List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos, int fortune) {
        if (this instanceof Shearable s && level instanceof ServerLevel server) s.shear(server, SoundSource.PLAYERS, item);
        return new ArrayList<>();
    }
}