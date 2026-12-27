package dev.universalcraft.world.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CustomData.class)
public interface CustomDataAccess {
    @Accessor("tag") CompoundTag universalcraft$tag();

    @Invoker("<init>")
    static CustomData universalcraft$create(CompoundTag tag) {
        throw new AssertionError();
    }
}
