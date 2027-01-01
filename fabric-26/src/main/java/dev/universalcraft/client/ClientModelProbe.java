package dev.universalcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.client.mixin.ItemStackRenderStateAccess;
import dev.universalcraft.client.mixin.LayerRenderStateAccess;
import dev.universalcraft.models.ClientModels26;
import dev.universalcraft.models.ModelsItemModel26;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;

/**
 * Client smoke tests only. -Duc.probe.mods=library,example+ checks both mods, requiring items from example.
 * CLIENT_STARTED can precede the first resource reload. Report registrations after that reload, then
 * exercise GUI submission in a private collector on first join when item components have been bound.
 */
public final class ClientModelProbe {
    private static final Logger LOG = LoggerFactory.getLogger(ClientModelProbe.class);
    private static final String MENU = ".universalcraft-client-menu-ready";
    private static final String MODELS = ".universalcraft-client-models-ready";
    private static boolean armed;
    private static boolean scanned;

    private ClientModelProbe() {}

    /** The initial reload completes even when the loading overlay hasn't received a client tick. */
    public static void onReload(Minecraft client, ReloadInstance reload) {
        String request = System.getProperty("uc.probe.mods");
        if (request == null || armed) return;
        armed = true;
        LOG.info("UC model probe armed for the initial resource reload");
        reload.done().whenComplete((ignored, error) -> client.schedule(() -> {
            if (error != null) {
                LOG.error("UC model probe could not start because resource loading failed", error);
                String failure = "FAIL initial resource reload " + error + "\n";
                publish(MENU, "MENU_FAIL\n" + failure);
                publish(MODELS, "MODELS_FAIL\n" + failure);
                return;
            }
            var loaded = new HashSet<String>();
            for (var mod : FabricLoader.getInstance().getAllMods()) loaded.add(mod.getMetadata().getId());
            publish(MENU, ModelProbeReport.menu(request, loaded, BuiltInRegistries.ITEM.keySet(),
                    id -> BuiltInRegistries.ITEM.getValue(id).builtInRegistryHolder().areComponentsBound()));
            // RegistryDataCollector applies item components during connection setup. Wait for the
            // play connection and let other join listeners finish before resolving default stacks.
            ClientPlayConnectionEvents.JOIN.register((handler, sender, joined) -> joined.schedule(() -> {
                if (scanned) return;
                scanned = true;
                if (joined.level == null || joined.player == null) {
                    publish(MODELS, "MODELS_FAIL\nFAIL missing client level or player after join\n");
                    return;
                }
                LOG.info("UC model probe starting item checks after world join");
                publish(MODELS, ModelProbeReport.run(request, loaded, BuiltInRegistries.ITEM.keySet(), id -> check(joined, id)));
            }));
        }));
    }

    private static void publish(String file, String report) {
        var output = FabricLoader.getInstance().getGameDir().resolve(file);
        try {
            var temp = Files.createTempFile(output.getParent(), ".uc-models-", ".tmp");
            Files.writeString(temp, report);
            Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            LOG.info("UC model probe published {}", report.lines().findFirst().orElseThrow());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not publish the client model probe report", e);
        }
    }

    private static String check(Minecraft client, Identifier id) {
        var item = BuiltInRegistries.ITEM.getValue(id);
        if (!item.builtInRegistryHolder().areComponentsBound()) return "unbound item components after join";
        ItemStack stack = item.getDefaultInstance();
        if (stack.isEmpty()) return "empty default stack";
        Identifier key = stack.get(DataComponents.ITEM_MODEL);
        if (key == null) return "missing item model component";
        var model = client.getModelManager().getItemModel(key);
        if (model == null || model instanceof MissingItemModel) return "missing model " + key;

        var state = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GUI, client.level, client.player, 0);
        if (state.isEmpty()) return "no GUI layers for " + key;
        var layers = (ItemStackRenderStateAccess) state;
        for (int i = 0; i < layers.universalcraft$activeLayerCount(); i++) {
            var quads = ((LayerRenderStateAccess) layers.universalcraft$layers()[i]).universalcraft$quads();
            if (quads != null) for (var quad : quads.all()) {
                if (missing(quad.materialInfo().sprite())) return "missing texture in " + key + " layer " + i;
            }
        }
        if (model instanceof ModelsItemModel26 && missingForgeTexture(client, stack)) return "missing Forge texture in " + key;

        var storage = new SubmitNodeStorage();
        state.submit(new PoseStack(), storage, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        boolean submitted = storage.getSubmitsPerOrder().values().stream()
                .flatMap(order -> order.allPhases().stream()).anyMatch(phase -> !phase.isEmpty());
        return submitted || !storage.seeThrough().isEmpty() ? null : "no render submissions for " + key;
    }

    // ModelsItemModel26 sends its quads straight to Fabric's emitter, bypassing the vanilla layer list.
    private static boolean missingForgeTexture(Minecraft client, ItemStack stack) {
        var resolved = ClientModels26.itemModel(stack, client.level, client.player, 0, true);
        if (ClientModels26.isStacksOwn(resolved, stack)) return false;
        var drawn = resolved.applyTransform(ItemDisplayContext.GUI, new PoseStack(), false);
        var random = RandomSource.create();
        for (var pass : drawn.getRenderPasses(stack, true)) {
            for (var type : pass.getRenderTypes(stack, true)) {
                for (Direction side : new Direction[]{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
                        Direction.WEST, Direction.EAST, null}) {
                    random.setSeed(42L);
                    for (var quad : pass.getQuads(null, side, random, ModelData.EMPTY, type)) {
                        if (missing(quad.getSprite())) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean missing(TextureAtlasSprite sprite) {
        return sprite == null || MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name());
    }
}
