package net.neoforged.fml.config;

import dev.universalcraft.neo.NeoConfigs;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class ModConfigs {
    public static List<ModConfig> getModConfigs(String modId) {
        return NeoConfigs.all().stream().filter(c -> c.getModId().equals(modId)).toList();
    }

    public static List<String> getConfigFileNames(String modId, ModConfig.Type type) {
        return getModConfigs(modId).stream().filter(c -> c.getType() == type).map(ModConfig::getFileName).toList();
    }

    public static Set<ModConfig> getConfigSet(ModConfig.Type type) {
        return NeoConfigs.all().stream().filter(c -> c.getType() == type).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static Map<String, ModConfig> getFileMap() {
        Map<String, ModConfig> out = new LinkedHashMap<>();
        for (ModConfig c : NeoConfigs.all()) out.put(c.getFileName(), c);
        return out;
    }
}
