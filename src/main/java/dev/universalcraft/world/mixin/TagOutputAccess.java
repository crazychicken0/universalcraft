package dev.universalcraft.world.mixin;

import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TagValueOutput.class)
public interface TagOutputAccess {
    @Accessor("output") CompoundTag universalcraft$tag();

    @Invoker("<init>")
    static TagValueOutput universalcraft$create(ProblemReporter problems, DynamicOps<Tag> ops, CompoundTag tag) {
        throw new AssertionError();
    }
}
