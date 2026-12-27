package dev.universalcraft.shim;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.Map;

/** tinkers6's reload listener shims (see T6JsonReloadListener). */
public final class T6Reload {
    private static final Logger LOGGER = LogUtils.getLogger();

    private T6Reload() {
    }

    /**
     * SimpleJsonResourceReloadListener.scanDirectory(ResourceManager, String, Gson, Map) as 1.20.1 had it: every
     * "directory/**.json" parsed with the Gson; a file that fails is logged and skipped, a second file for an id is
     * an error.
     */
    public static void scanDirectory(ResourceManager manager, String directory, Gson gson, Map<ResourceLocation, JsonElement> out) {
        FileToIdConverter lister = FileToIdConverter.json(directory);
        for (Map.Entry<ResourceLocation, Resource> entry : lister.listMatchingResources(manager).entrySet()) {
            ResourceLocation file = entry.getKey();
            ResourceLocation id = lister.fileToId(file);
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = GsonHelper.fromJson(gson, reader, JsonElement.class);
                JsonElement previous = out.put(id, json);
                if (previous != null) throw new IllegalStateException("Duplicate data file ignored with ID " + id);
            } catch (IllegalArgumentException | IOException | JsonParseException e) {
                LOGGER.error("Couldn't parse data file {} from {}", id, file, e);
            }
        }
    }
}
