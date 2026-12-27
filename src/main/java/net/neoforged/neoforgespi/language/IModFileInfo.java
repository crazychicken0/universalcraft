package net.neoforged.neoforgespi.language;

import net.neoforged.neoforgespi.locating.IModFile;

import java.util.List;
import java.util.Map;

public interface IModFileInfo {
    List<IModInfo> getMods();

    boolean showAsResourcePack();

    boolean showAsDataPack();

    Map<String, Object> getFileProperties();

    String getLicense();

    String versionString();

    List<String> usesServices();

    IModFile getFile();

    IConfigurable getConfig();
}
