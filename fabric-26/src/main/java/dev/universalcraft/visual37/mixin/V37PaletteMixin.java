package dev.universalcraft.visual37.mixin;

import java.util.Optional;
import net.minecraft.client.renderer.texture.atlas.sources.PalettedPermutations;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Paletted permutations of older packs name palette images by their path under textures/; 26.4 looks under
 * textures/palettes/. An image that is not there is looked for where the old game looked. The old key of the armour trims,
 * which the game no longer ships, is today's trim_base (the same eight greys), and each
 * material's palette is under palettes/trim/.
 */
@Mixin(PalettedPermutations.class)
public abstract class V37PaletteMixin {
    @Redirect(method = "loadPaletteEntryFromImage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/resources/ResourceManager;getResource(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;"))
    private static Optional<Resource> v37$oldPalettePath(ResourceManager resources, Identifier file) {
        Optional<Resource> found = resources.getResource(file);
        String path = file.getPath();
        if (found.isPresent() || !path.startsWith("textures/palettes/")) {
            return found;
        }
        String old = "textures/palettes/trims/color_palettes/";
        if (file.getNamespace().equals("minecraft") && path.startsWith(old)) {
            // The game's trim palettes: trim_palette is trim_base now, a material's is palettes/trim/<material>.
            String name = path.substring(old.length());
            return resources.getResource(Identifier.withDefaultNamespace(name.equals("trim_palette.png")
                    ? "textures/palettes/trim_base.png" : "textures/palettes/trim/" + name));
        }
        return resources.getResource(Identifier.fromNamespaceAndPath(file.getNamespace(), "textures/" + path.substring("textures/palettes/".length())));
    }
}
