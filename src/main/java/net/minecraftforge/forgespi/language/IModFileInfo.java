package net.minecraftforge.forgespi.language;

import net.minecraftforge.forgespi.locating.IModFile;

import java.util.List;

/** What a mod file says about the mods in it. */
public interface IModFileInfo {
    List<IModInfo> getMods();

    IModFile getFile();

    String versionString();
}