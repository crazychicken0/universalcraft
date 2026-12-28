package dev.universalcraft.legacy.forge.fml.common;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public class Loader {
    private static final Loader INSTANCE = new Loader();

    public static Loader instance() {
        return INSTANCE;
    }

    public static boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    public Map<String, ModContainer> getIndexedModList() {
        Map<String, ModContainer> out = new LinkedHashMap<>();
        FabricLoader.getInstance().getAllMods().forEach(m -> out.put(m.getMetadata().getId(), m.getMetadata()::getName));
        return out;
    }
}
