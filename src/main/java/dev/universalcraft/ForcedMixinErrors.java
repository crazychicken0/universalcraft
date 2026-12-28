package dev.universalcraft;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * When a mod was converted although it has problems, a mixin of a converted mod that the game refuses is logged and left
 * out, rather than stopping the game: the static checks cannot find every such one. Other mods' mixins are not touched.
 */
public final class ForcedMixinErrors implements IMixinErrorHandler {
    private static final Set<String> CONFIGS = ConcurrentHashMap.newKeySet();
    private static final Pattern NAME = Pattern.compile("\"([^\"]+\\.json)\"");

    static void register() {
        boolean forced = false;
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            var meta = mod.getMetadata();
            forced |= meta.containsCustomValue("universalcraft:forced");
            if (!meta.containsCustomValue("universalcraft:neoforge") && !meta.containsCustomValue("universalcraft:source")) continue;
            var file = mod.findPath("fabric.mod.json");
            if (file.isEmpty()) continue;
            try {
                String json = new String(Files.readAllBytes(file.get()), StandardCharsets.UTF_8);
                int at = json.indexOf("\"mixins\"");
                int end = at < 0 ? -1 : json.indexOf(']', at);
                if (end < 0) continue;
                for (Matcher m = NAME.matcher(json.substring(at, end)); m.find(); ) CONFIGS.add(m.group(1));
            } catch (IOException e) {
                LoggerFactory.getLogger("UniversalCraft").warn("Could not read the mixins of {}", meta.getId(), e);
            }
        }
        if (forced) Mixins.registerErrorHandlerClass(ForcedMixinErrors.class.getName());
    }

    @Override
    public ErrorAction onPrepareError(IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return decide(mixin, action);
    }

    @Override
    public ErrorAction onApplyError(String target, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return decide(mixin, action);
    }

    private static ErrorAction decide(IMixinInfo mixin, ErrorAction action) {
        return mixin != null && CONFIGS.contains(mixin.getConfig().getName()) ? ErrorAction.WARN : action;
    }
}
