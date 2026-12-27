package dev.universalcraft.forge.mixin37;

import java.util.Collection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1 collected a creative tab's contents into a map, so a mod that listed a stack twice got it once; the game
 * itself throws, which closes it when the creative inventory opens. Tabs of converted Forge mods keep Forge's way.
 */
@Mixin(targets = "net.minecraft.world.item.CreativeModeTab$ItemDisplayBuilder")
public abstract class V37TabBuilderMixin {
    @Shadow
    @Final
    public Collection<ItemStack> tabContents;

    @Shadow
    @Final
    private CreativeModeTab tab;

    @Inject(method = "accept", at = @At("HEAD"), cancellable = true)
    private void v37$onceOnly(ItemStack stack, @Coerce Object visibility, CallbackInfo info) {
        if (!((Enum<?>) visibility).name().equals("SEARCH_TAB_ONLY") && stack.getCount() == 1 && tabContents.contains(stack)) {
            ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (id != null && ModList.get().isLoaded(id.getNamespace())) {
                info.cancel();
            }
        }
    }
}
