package dev.universalcraft.legacy;

import dev.universalcraft.legacy.mc.UniversalCraftLog;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** UniversalCraft's runtime on Legacy Fabric 1.12.2: says it is there and which loaded mods depend on it. */
public final class UniversalCraft112 implements ModInitializer {
    @Override
    public void onInitialize() {
        StringBuilder converted = new StringBuilder();
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            if (m.getMetadata().getDependencies().stream().anyMatch(d -> d.getModId().equals("universalcraft"))) {
                converted.append(converted.length() == 0 ? "" : ", ").append(m.getMetadata().getId());
            }
        }
        UniversalCraftLog.LOG.info("UniversalCraft runtime for Minecraft 1.12.2 on Java {} ready; converted mods: [{}]",
                System.getProperty("java.version"), converted);
    }
}