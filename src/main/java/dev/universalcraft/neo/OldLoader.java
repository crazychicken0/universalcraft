package dev.universalcraft.neo;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.LoadingModList;

/** The part of FMLLoader that was static up to NeoForge 21.8. The converter sends calls here; see core.NeoAdapter. */
public final class OldLoader {
    private OldLoader() {
    }

    public static Dist getDist() {
        return FMLEnvironment.getDist();
    }

    public static boolean isProduction() {
        return FMLEnvironment.isProduction();
    }

    public static LoadingModList getLoadingModList() {
        return LoadingModList.get();
    }
}
