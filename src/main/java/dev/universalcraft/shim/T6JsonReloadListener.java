package dev.universalcraft.shim;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

/**
 * What mods' JSON reload listeners extend instead of SimpleJsonResourceReloadListener ("extend" rule). Until 1.21.2
 * it was made from a Gson and a directory, and read every JSON file under it with that Gson into a map of ids to
 * JsonElement; prepare does exactly that again (T6Reload.scanDirectory). The game's own codec and lister, given to
 * the superclass, are not used.
 */
public abstract class T6JsonReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    private final Gson universalcraft$gson;
    private final String universalcraft$directory;

    protected T6JsonReloadListener(Gson gson, String directory) {
        super(ExtraCodecs.JSON, FileToIdConverter.json(directory));
        this.universalcraft$gson = gson;
        this.universalcraft$directory = directory;
    }

    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> out = new HashMap<>();
        T6Reload.scanDirectory(manager, universalcraft$directory, universalcraft$gson, out);
        return out;
    }
}
