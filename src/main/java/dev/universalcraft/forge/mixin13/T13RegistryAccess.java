package dev.universalcraft.forge.mixin13;

import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** tinkers13: a registry's lookup maps, so that a Forge id can name the game's entry (T13ForgeAttributes.alias). */
@Mixin(MappedRegistry.class)
public interface T13RegistryAccess<T> {
    @Accessor("byLocation")
    Map<ResourceLocation, Holder.Reference<T>> universalcraft$byLocation();

    @Accessor("byKey")
    Map<ResourceKey<T>, Holder.Reference<T>> universalcraft$byKey();
}
