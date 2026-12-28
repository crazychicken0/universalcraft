package dev.universalcraft.legacy;

import net.minecraft.util.StringRepresentable;

public interface IStringSerializable extends StringRepresentable {
    String func_176610_l();

    @Override
    default String getSerializedName() {
        return func_176610_l();
    }
}
