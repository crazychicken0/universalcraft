package net.neoforged.fml.loading;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public enum FMLPaths {
    GAMEDIR("."), JIJ_CACHEDIR(".cache/embedded_mods"), MODSDIR("mods"), CONFIGDIR("config"), FMLCONFIG("config/fml.toml");

    private final Path relative;

    FMLPaths(String path) {
        relative = Path.of(path);
    }

    public Path relative() {
        return relative;
    }

    public Path get() {
        FabricLoader loader = FabricLoader.getInstance();
        Path path = switch (this) {
            case GAMEDIR -> loader.getGameDir();
            case CONFIGDIR -> loader.getConfigDir();
            case FMLCONFIG -> loader.getConfigDir().resolve("fml.toml");
            default -> loader.getGameDir().resolve(relative);
        };
        return path.toAbsolutePath().normalize();
    }

    public static Path getOrCreateGameRelativePath(Path path) {
        Path out = GAMEDIR.get().resolve(path);
        try {
            Files.createDirectories(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }
}
