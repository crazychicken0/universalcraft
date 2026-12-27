package dev.universalcraft.forge.mixin20;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TagEntry.class)
public interface T20TagEntryAccess {
    @Accessor("id")
    ResourceLocation universalcraft$id();

    @Accessor("tag")
    boolean universalcraft$tag();

    @Accessor("required")
    boolean universalcraft$required();
}
