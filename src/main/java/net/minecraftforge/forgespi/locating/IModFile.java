package net.minecraftforge.forgespi.locating;

import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.language.ModFileScanData;

import java.nio.file.Path;
import java.util.List;

/** One mod jar. */
public interface IModFile {
    Path findResource(String... pathName);

    Path getFilePath();

    String getFileName();

    List<IModInfo> getModInfos();

    IModFileInfo getModFileInfo();

    ModFileScanData getScanResult();
}