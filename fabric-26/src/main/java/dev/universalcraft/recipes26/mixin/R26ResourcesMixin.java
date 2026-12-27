package dev.universalcraft.recipes26.mixin;

import dev.universalcraft.recipes26.R26Recipes;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * recipes26: item components are bound here (server start: WorldLoader; /reload: MinecraftServer.reloadResources), and
 * RecipeManager.finalizeRecipeLoading follows in both. Old serializers' recipes are read at that point (R26Recipes).
 */
@Mixin(ReloadableServerResources.class)
abstract class R26ResourcesMixin {
    @Shadow @Final private ReloadableServerRegistries.Holder fullRegistryHolder;
    @Shadow @Final private RecipeManager recipes;

    @Inject(method = "updateComponentsAndStaticRegistryTags", at = @At("TAIL"))
    private void universalcraft$readOldRecipes(CallbackInfo ci) {
        R26Recipes.resolve(fullRegistryHolder.lookup(), recipes);
    }
}
