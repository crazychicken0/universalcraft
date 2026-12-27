package net.neoforged.fml.loading;

import dev.universalcraft.neo.NeoMods;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.fml.loading.moddiscovery.ModInfo;

import java.util.List;

public class LoadingModList {
    private static final LoadingModList INSTANCE = new LoadingModList();

    public static LoadingModList get() {
        return INSTANCE;
    }

    public List<ModFileInfo> getModFiles() {
        return NeoMods.files();
    }

    public ModFileInfo getModFileById(String id) {
        ModInfo mod = NeoMods.infos().get(id);
        return mod == null ? null : mod.getOwningFile();
    }

    public List<ModInfo> getMods() {
        return List.copyOf(NeoMods.infos().values());
    }

    /** Fabric has already refused to start if a mod is broken. */
    public boolean hasErrors() {
        return false;
    }
}
