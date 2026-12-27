package net.neoforged.fml;

import dev.universalcraft.neo.NeoMods;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFile;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

public class ModList {
    private static final ModList INSTANCE = new ModList();

    public static ModList get() {
        return INSTANCE;
    }

    public List<IModFileInfo> getModFiles() {
        return List.copyOf(NeoMods.files());
    }

    public IModFileInfo getModFileById(String id) {
        return LoadingModList.get().getModFileById(id);
    }

    public Optional<? extends ModContainer> getModContainerById(String id) {
        return Optional.ofNullable(NeoMods.containers().get(id));
    }

    public List<IModInfo> getMods() {
        return List.copyOf(NeoMods.infos().values());
    }

    public boolean isLoaded(String id) {
        return NeoMods.infos().containsKey(id);
    }

    public int size() {
        return NeoMods.infos().size();
    }

    /** Annotations in converted NeoForge mods. Mods made for Fabric announce themselves by entrypoints instead. */
    public List<ModFileScanData> getAllScanData() {
        return NeoMods.converted().stream().map(ModFile::getScanResult).toList();
    }

    public void forEachModFile(Consumer<IModFile> action) {
        NeoMods.files().forEach(f -> action.accept(f.getFile()));
    }

    public <T> Stream<T> applyForEachModFile(Function<IModFile, T> function) {
        return NeoMods.files().stream().map(ModFileInfo::getFile).map(function);
    }

    public void forEachModContainer(BiConsumer<String, ModContainer> action) {
        NeoMods.containers().forEach(action);
    }

    public List<ModContainer> getSortedMods() {
        return List.copyOf(NeoMods.containers().values());
    }

    public void forEachModInOrder(Consumer<ModContainer> action) {
        getSortedMods().forEach(action);
    }

    public <T> Stream<T> applyForEachModContainer(Function<ModContainer, T> function) {
        return getSortedMods().stream().map(function);
    }
}
