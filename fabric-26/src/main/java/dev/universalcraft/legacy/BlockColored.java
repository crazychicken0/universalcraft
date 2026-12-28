package dev.universalcraft.legacy;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class BlockColored extends Block {
    public static final EnumProperty<DyeColor> field_176581_a = EnumProperty.create("color", DyeColor.class);

    public BlockColored(Material material) {
        super(material);
        func_180632_j(field_176227_L.func_177621_b());
    }

    @Override
    public BlockStateContainer func_180661_e() {
        return new BlockStateContainer(this, new Property<?>[] {field_176581_a});
    }

    @Override
    public BlockState func_176203_a(int meta) {
        return func_176223_P().setValue(field_176581_a, DyeColor.byId(meta));
    }

    @Override
    public int func_176201_c(BlockState state) {
        return state.getValue(field_176581_a).getId();
    }

    @Override
    public int func_180651_a(BlockState state) {
        return func_176201_c(state);
    }
}
