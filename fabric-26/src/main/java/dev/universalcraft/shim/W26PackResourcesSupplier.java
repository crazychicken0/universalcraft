package dev.universalcraft.shim;

import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;

import java.util.stream.Stream;

/** Legacy suppliers open one primary pack for metadata and one full pack already containing its overlays. */
public interface W26PackResourcesSupplier extends Pack.ResourcesSupplier {
    PackResources openPrimary(PackLocationInfo location);

    PackResources openFull(PackLocationInfo location, Pack.Metadata metadata);

    @Override
    default PackMetadataResources openMetadata(PackLocationInfo location) {
        return openPrimary(location);
    }

    @Override
    default Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata metadata) {
        return Stream.of(openFull(location, metadata));
    }
}
