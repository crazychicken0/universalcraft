package dev.universalcraft.forge.mixin;

import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The copy for 26.4, which changes nothing. On 1.21.10 it tells old recipe serializers which recipe file is being read.
 * 26.4 reads recipes as a registry and RecipeSerializer is a final class there, so mods cannot implement it and the
 * shim that would need the id (OldRecipeSerializer) does not exist on 26.4: those mods stay blocked.
 */
@Mixin(SimpleJsonResourceReloadListener.class)
abstract class OldRecipeIdMixin {
}