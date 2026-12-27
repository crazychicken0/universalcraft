package dev.universalcraft.forge.mixin24;

import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.tags.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** tinkers24: the registry's one set for a tag, made if need be and filled when tags are bound. */
@Mixin(MappedRegistry.class)
public interface T24TagRegistryAccess<T> {
    @Invoker("getOrCreateTagForRegistration")
    HolderSet.Named<T> universalcraft$tagSet(TagKey<T> tag);
}