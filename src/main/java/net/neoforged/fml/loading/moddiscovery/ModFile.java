package net.neoforged.fml.loading.moddiscovery;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class ModFile implements IModFile {
    private final String fabricId;
    ModFileInfo info;
    private ModFileScanData scan;

    /** Not part of NeoForge. */
    public ModFile(String fabricId) {
        this.fabricId = fabricId;
    }

    private Optional<net.fabricmc.loader.api.ModContainer> mod() {
        return FabricLoader.getInstance().getModContainer(fabricId);
    }

    @Override
    public String getId() {
        return fabricId;
    }

    @Override
    public Type getType() {
        return Type.MOD;
    }

    /** The jar, or for a bundled mod the root of the jar's contents. */
    @Override
    public Path getFilePath() {
        var mod = mod().orElseThrow();
        if (mod.getOrigin().getKind() == ModOrigin.Kind.PATH) return mod.getOrigin().getPaths().get(0);
        return mod.getRootPaths().get(0);
    }

    @Override
    public Path findResource(String... pathName) {
        String path = String.join("/", pathName);
        var mod = mod().orElseThrow();
        return mod.findPath(path).orElseGet(() -> mod.getRootPaths().get(0).resolve(path));
    }

    @Override
    public String getFileName() {
        return String.valueOf(getFilePath().getFileName());
    }

    @Override
    public List<IModInfo> getModInfos() {
        return info.getMods();
    }

    @Override
    public ModFileInfo getModFileInfo() {
        return info;
    }

    @Override
    public synchronized ModFileScanData getScanResult() {
        if (scan == null) scan = Scanner.scan(mod().map(net.fabricmc.loader.api.ModContainer::getRootPaths).orElse(List.of()), info);
        return scan;
    }

    @Override
    public String toString() {
        return "Mod File: " + fabricId;
    }
}
