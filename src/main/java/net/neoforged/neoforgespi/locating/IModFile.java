package net.neoforged.neoforgespi.locating;

import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.nio.file.Path;
import java.util.List;

public interface IModFile {
    String getId();

    Type getType();

    Path getFilePath();

    /** As NeoForge 21.8 and older had it. */
    Path findResource(String... pathName);

    List<IModInfo> getModInfos();

    ModFileScanData getScanResult();

    String getFileName();

    IModFileInfo getModFileInfo();

    enum Type {
        MOD, LIBRARY, GAMELIBRARY
    }
}
