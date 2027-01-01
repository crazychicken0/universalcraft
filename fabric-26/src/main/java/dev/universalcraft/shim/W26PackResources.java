package dev.universalcraft.shim;

import net.minecraft.server.packs.AbstractPackMetadataResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;

/** Older custom pack subclasses inherit metadata handling and supply the remaining PackResources methods. */
public abstract class W26PackResources extends AbstractPackMetadataResources implements PackResources {
    protected W26PackResources(PackLocationInfo location) {
        super(location);
    }
}
