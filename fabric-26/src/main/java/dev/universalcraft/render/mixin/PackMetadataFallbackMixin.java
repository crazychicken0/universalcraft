package dev.universalcraft.render.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A pack a mod makes in code answers only for the metadata type it was written against, which is the fallback one since
 * the client and server types came (the converter points the old one there). The game asks for that only when reading
 * the typed one fails, so it is asked here when the typed one is not there.
 */
@Mixin(Pack.class)
abstract class PackMetadataFallbackMixin {
    @WrapOperation(method = "readPackMetadata", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/server/packs/PackMetadataResources;getMetadataSection(Lnet/minecraft/server/packs/metadata/MetadataSectionType;)Ljava/lang/Object;"))
    private static Object universalcraft$orFallback(PackMetadataResources pack, MetadataSectionType<?> type, Operation<Object> original)
            throws java.io.IOException {
        Object section = original.call(pack, type);
        return section != null ? section : original.call(pack, PackMetadataSection.FALLBACK_TYPE);
    }
}