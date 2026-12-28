package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ItemBlock extends Item {
    public final Block field_150939_a;

    public ItemBlock(Block block) {
        this.field_150939_a = block;
    }

    public Block func_179223_d() {
        return field_150939_a;
    }

    public boolean func_179222_a(Level world, BlockPos pos, Direction side, Player player, ItemStack stack) {
        return true;
    }

    public boolean func_179224_a(Level world, Player player, BlockPos pos, ItemStack stack) {
        return false;
    }
}
