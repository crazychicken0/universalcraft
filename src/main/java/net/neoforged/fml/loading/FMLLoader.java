package net.neoforged.fml.loading;

import dev.universalcraft.neo.NeoMods;
import net.fabricmc.loader.api.FabricLoader;
import net.neoforged.api.distmarker.Dist;

import java.nio.file.Path;

/** The loader as NeoForge 21.9 and later show it; {@link OldLoader} has what used to be static. */
public final class FMLLoader {
    private static final FMLLoader INSTANCE = new FMLLoader();
    private static final VersionInfo VERSION = new VersionInfo(NeoMods.NEOFORGE_VERSION, FabricLoader.getInstance().getModContainer("minecraft")
            .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("1.21.10"), "20251010.172816");

    private FMLLoader() {
    }

    public static FMLLoader getCurrent() {
        return INSTANCE;
    }

    public static FMLLoader getCurrentOrNull() {
        return INSTANCE;
    }

    public Dist getDist() {
        return FMLEnvironment.getDist();
    }

    public boolean isProduction() {
        return FMLEnvironment.isProduction();
    }

    public LoadingModList getLoadingModList() {
        return LoadingModList.get();
    }

    public Path getGameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    public VersionInfo getVersionInfo() {
        return VERSION;
    }

    public ClassLoader getCurrentClassLoader() {
        return FMLLoader.class.getClassLoader();
    }

    public static VersionInfo versionInfo() {
        return VERSION;
    }

    public static Path getGamePath() {
        return FMLPaths.GAMEDIR.get();
    }
}
