package net.minecraftforge.fml.loading;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public enum FMLPaths {
    GAMEDIR(""),
    MODSDIR("mods"),
    CONFIGDIR("config"),
    FMLCONFIG("config/fml.toml");

    private final Path relative;

    FMLPaths(String relative) {
        this.relative = Path.of(relative);
    }

    public Path relative() {
        return relative;
    }

    public Path get() {
        FabricLoader loader = FabricLoader.getInstance();
        Path game = loader.getGameDir().toAbsolutePath().normalize();
        return switch (this) {
            case GAMEDIR -> game;
            // Launchers may move Fabric's config folder.
            case CONFIGDIR -> loader.getConfigDir().toAbsolutePath().normalize();
            case FMLCONFIG -> CONFIGDIR.get().resolve("fml.toml");
            case MODSDIR -> game.resolve(relative);
        };
    }

    public static Path getOrCreateGameRelativePath(Path path) {
        Path dir = GAMEDIR.get().resolve(path);
        try {
            return Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
