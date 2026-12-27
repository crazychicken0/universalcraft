package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeLoot;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.Executor;

/** The resources loot tables are loaded from, for the pool names Forge read from them (ForgeLoot). */
@Mixin(ReloadableServerRegistries.class)
abstract class T8ReloadRegistriesMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private static void universalcraft$resources(LayeredRegistryAccess<RegistryLayer> registries, List<Registry.PendingTags<?>> tags,
                                                 ResourceManager resources, Executor executor,
                                                 CallbackInfoReturnable<?> cir) {
        ForgeLoot.loadingResources(resources);
    }
}
