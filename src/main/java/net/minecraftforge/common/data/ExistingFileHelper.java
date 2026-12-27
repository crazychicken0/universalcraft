package net.minecraftforge.common.data;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * tinkers13: stand-in for Forge's data generation file checker. Forge makes one only for GatherDataEvent
 * (getExistingFileHelper), which is posted only when a developer generates data files, never in a game; Mantle and
 * Tinkers' Construct never construct one (see tinkers13 NOTES.md), and their game code hands null where it takes one.
 * Every method throws, so a use outside data generation fails loudly instead of answering wrongly. The resource type
 * descriptions (ResourceType, IResourceType) are plain values and work as in Forge.
 */
public class ExistingFileHelper {
    private static UnsupportedOperationException dataGenOnly(String what) {
        return new UnsupportedOperationException("UniversalCraft: ExistingFileHelper." + what + " is part of Forge's data generation, which is not supported");
    }

    public ExistingFileHelper(Collection<Path> existingPacks, Set<String> existingMods, boolean enable, @Nullable String assetIndex, @Nullable File assetsDir) {
        throw dataGenOnly("<init>");
    }

    public boolean isEnabled() {
        throw dataGenOnly("isEnabled");
    }

    public boolean exists(ResourceLocation loc, PackType packType) {
        throw dataGenOnly("exists");
    }

    public boolean exists(ResourceLocation loc, IResourceType type) {
        throw dataGenOnly("exists");
    }

    public boolean exists(ResourceLocation loc, PackType packType, String pathSuffix, String pathPrefix) {
        throw dataGenOnly("exists");
    }

    public void trackGenerated(ResourceLocation loc, IResourceType type) {
        throw dataGenOnly("trackGenerated");
    }

    public void trackGenerated(ResourceLocation loc, PackType packType, String pathSuffix, String pathPrefix) {
        throw dataGenOnly("trackGenerated");
    }

    public Resource getResource(ResourceLocation loc, PackType packType, String pathSuffix, String pathPrefix) throws FileNotFoundException {
        throw dataGenOnly("getResource");
    }

    public Resource getResource(ResourceLocation loc, PackType packType) throws FileNotFoundException {
        throw dataGenOnly("getResource");
    }

    public List<Resource> getResourceStack(ResourceLocation loc, PackType packType) {
        throw dataGenOnly("getResourceStack");
    }

    /** Where a kind of generated file lives: the pack type, the file suffix and the folder prefix. */
    public interface IResourceType {
        PackType getPackType();

        String getSuffix();

        String getPrefix();
    }

    public static class ResourceType implements IResourceType {
        final PackType packType;
        final String suffix, prefix;

        public ResourceType(PackType type, String suffix, String prefix) {
            this.packType = type;
            this.suffix = suffix;
            this.prefix = prefix;
        }

        @Override
        public PackType getPackType() {
            return packType;
        }

        @Override
        public String getSuffix() {
            return suffix;
        }

        @Override
        public String getPrefix() {
            return prefix;
        }
    }
}
