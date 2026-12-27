package net.minecraftforge.fml.loading;

import net.minecraftforge.api.distmarker.Dist;

import java.nio.file.Path;

public class FMLLoader {
    public static Dist getDist() {
        return FMLEnvironment.dist;
    }

    public static Path getGamePath() {
        return FMLPaths.GAMEDIR.get();
    }

    public static boolean isProduction() {
        return FMLEnvironment.production;
    }
}
