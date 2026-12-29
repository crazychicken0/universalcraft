package net.minecraftforge.fml;

import dev.universalcraft.forge.ForgeMods;
import net.minecraftforge.forgespi.language.IModInfo;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/** Every installed mod, native Fabric ones included, so that converted mods find the mods they integrate with. */
public class ModList {
    private static final ModList INSTANCE = new ModList();

    public static ModList get() {
        return INSTANCE;
    }

    public boolean isLoaded(String modId) {
        return ForgeMods.all().containsKey(modId);
    }

    public net.minecraftforge.forgespi.language.IModFileInfo getModFileById(String modId) {
        return dev.universalcraft.forge.ForgeModFile.of(modId);
    }

    public int size() {
        return ForgeMods.all().size();
    }

    public Optional<? extends ModContainer> getModContainerById(String modId) {
        return Optional.ofNullable(ForgeMods.all().get(modId));
    }

    public Optional<? extends ModContainer> getModContainerByObject(Object mod) {
        return ForgeMods.all().values().stream().filter(m -> m.getMod() == mod && mod != null).findFirst();
    }

    @SuppressWarnings("unchecked")
    public <T> Optional<T> getModObjectById(String modId) {
        return getModContainerById(modId).map(m -> (T) m.getMod());
    }

    public List<IModInfo> getMods() {
        return ForgeMods.all().values().stream().map(ModContainer::getModInfo).toList();
    }

    public void forEachModContainer(BiConsumer<String, ModContainer> action) {
        ForgeMods.all().forEach(action);
    }

    public void forEachModInOrder(Consumer<ModContainer> action) {
        ForgeMods.all().values().forEach(action);
    }

    public <T> Stream<T> applyForEachModContainer(Function<ModContainer, T> function) {
        return ForgeMods.all().values().stream().map(function);
    }
}
