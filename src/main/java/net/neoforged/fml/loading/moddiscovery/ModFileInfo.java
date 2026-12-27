package net.neoforged.fml.loading.moddiscovery;

import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ModFileInfo implements IModFileInfo, IConfigurable {
    private final ModFile file;
    private final IConfigurable config;
    private final String version;
    private final List<IModInfo> mods = new ArrayList<>();

    /** Not part of NeoForge. */
    public ModFileInfo(ModFile file, IConfigurable config, String version) {
        this.file = file;
        this.config = config;
        this.version = version;
        file.info = this;
    }

    /** Not part of NeoForge. */
    public ModInfo add(String id, String name, String description, String version, IConfigurable config) {
        ModInfo mod = new ModInfo(this, id, name, description, version, config);
        mods.add(mod);
        return mod;
    }

    @Override
    public List<IModInfo> getMods() {
        return mods;
    }

    @Override
    public ModFile getFile() {
        return file;
    }

    @Override
    public Map<String, Object> getFileProperties() {
        return this.<Map<String, Object>>getConfigElement("properties").orElse(Map.of());
    }

    @Override
    public boolean showAsResourcePack() {
        return this.<Boolean>getConfigElement("showAsResourcePack").orElse(false);
    }

    @Override
    public boolean showAsDataPack() {
        return this.<Boolean>getConfigElement("showAsDataPack").orElse(false);
    }

    @Override
    public <T> Optional<T> getConfigElement(String... key) {
        return config.getConfigElement(key);
    }

    @Override
    public List<? extends IConfigurable> getConfigList(String... key) {
        return config.getConfigList(key);
    }

    @Override
    public String getLicense() {
        return this.<String>getConfigElement("license").orElse("");
    }

    @Override
    public IConfigurable getConfig() {
        return this;
    }

    public URL getIssueURL() {
        return ModInfo.url(this.<String>getConfigElement("issueTrackerURL")).orElse(null);
    }

    @Override
    public String versionString() {
        return version;
    }

    @Override
    public List<String> usesServices() {
        return this.<List<String>>getConfigElement("services").orElse(List.of());
    }

    @Override
    public String toString() {
        return "ModFileInfo(" + file + ")";
    }
}
