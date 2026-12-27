package dev.universalcraft.models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * For the loader's deep dry run only (it calls this by name): what the running client does after start-up that needs no
 * window. Posts the events the client posts later and reads every model file of the converted mods as their loaders do.
 */
public final class C27DryRun {
    private C27DryRun() {
    }

    public static void run(List<String> bad) {
        step(bad, "colour handlers", () -> {
            // As the first model load does, before any model exists (start34).
            BlockColors colors = BlockColors.createDefault();
            for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) colors.getColoringProperties(block);
        });
        step(bad, "reload listeners", () -> {
            ReloadableResourceManager manager = new ReloadableResourceManager(PackType.CLIENT_RESOURCES);
            ForgeMods.post(mod -> new RegisterClientReloadListenersEvent(manager));
        });
        step(bad, "layer definitions", () -> {
            LayerDefinitions.createRoots();
        });
        step(bad, "additional models", () -> ForgeMods.post(mod -> new ModelEvent.RegisterAdditional(new LinkedHashSet<>())));
        step(bad, "model files", () -> models(bad));
        step(bad, "atlas files", () -> atlases(bad));
        // screens33: a mixin that does not apply shows when its target is loaded, in the game only when first drawn.
        step(bad, "screen and renderer mixins", () -> {
            for (String target : new String[] {
                    "net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher",
                    "net.minecraft.client.renderer.entity.EntityRenderDispatcher",
                    "net.minecraft.client.renderer.texture.SpriteContents",
                    "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen"}) {
                Class.forName(target, true, C27DryRun.class.getClassLoader());
            }
        });
    }

    /** start34: an atlas file that cannot be read is dropped whole, with every texture it lists. */
    private static void atlases(List<String> bad) throws IOException {
        var types = net.minecraft.client.core.registries.BuiltInClientRegistries.SPRITE_SOURCE_TYPE;
        // The dry run does not start the client's registries, so the game's own types are not there yet.
        if (!types.containsKey(Identifier.withDefaultNamespace("single"))) {
            net.minecraft.client.renderer.texture.atlas.SpriteSources.bootstrap((net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.texture.atlas.SpriteSource>>) types);
        }
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (mod.getMetadata().getCustomValue("universalcraft:forge") == null) continue;
            for (Path root : mod.getRootPaths()) {
                Path assets = root.resolve("assets");
                if (!Files.isDirectory(assets)) continue;
                try (Stream<Path> all = Files.walk(assets)) {
                    for (Path file : all.filter(p -> p.toString().replace('\\', '/').matches(".*assets/[^/]+/atlases/.*\\.json")).toList()) {
                        try (Reader r = Files.newBufferedReader(file)) {
                            net.minecraft.client.renderer.texture.atlas.SpriteSources.FILE_CODEC
                                    .parse(com.mojang.serialization.JsonOps.INSTANCE, JsonParser.parseReader(r)).getOrThrow();
                        } catch (RuntimeException e) {
                            bad.add("atlas file " + file + ": " + e.getMessage());
                        }
                    }
                }
            }
        }
    }

    private interface Step {
        void run() throws Exception;
    }

    private static void step(List<String> bad, String what, Step s) {
        try {
            s.run();
        } catch (Throwable e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) root = root.getCause();
            bad.add(what + ": " + root);
        }
    }

    private static void models(List<String> bad) throws IOException {
        Map<Identifier, JsonObject> files = new HashMap<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (mod.getMetadata().getCustomValue("universalcraft:forge") == null) continue;
            for (Path root : mod.getRootPaths()) {
                Path assets = root.resolve("assets");
                if (!Files.isDirectory(assets)) continue;
                try (Stream<Path> all = Files.walk(assets)) {
                    for (Path file : all.filter(p -> p.toString().endsWith(".json")).toList()) {
                        String rel = assets.relativize(file).toString().replace('\\', '/');
                        int slash = rel.indexOf('/');
                        if (slash < 0 || !rel.startsWith("models/", slash + 1)) continue;
                        try (Reader r = Files.newBufferedReader(file)) {
                            var json = JsonParser.parseReader(r);
                            if (json.isJsonObject()) {
                                files.put(Identifier.fromNamespaceAndPath(rel.substring(0, slash),
                                        rel.substring(slash + 8, rel.length() - 5)), json.getAsJsonObject());
                            }
                        }
                    }
                }
            }
        }
        ModelsLegacyModels.reload(files, java.util.Set.of());
        int read = 0, failed = 0;
        Map<String, String> byError = new java.util.TreeMap<>();
        for (Identifier id : files.keySet()) {
            if (!ModelsLegacyModels.hasForgeLoader(id)) continue;
            String loader = files.get(id).get("loader").getAsString();
            try {
                ModelsLegacyModels.resolved(id);
                var model = ModelsLegacyModels.get(id);
                read++;
                if (model != null && model.toString().contains("missing")) failed++;
            } catch (Throwable e) {
                failed++;
                byError.putIfAbsent(loader, id + ": " + e);
            }
        }
        org.slf4j.LoggerFactory.getLogger("UniversalCraft").info("dry run: {} model files with a Forge loader read, {} failed", read, failed);
        byError.forEach((loader, e) -> bad.add("model loader " + loader + ": " + e));
    }
}
