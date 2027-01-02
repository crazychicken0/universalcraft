package dev.universalcraft.models;

import com.google.gson.JsonObject;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBlockModel;
import dev.universalcraft.shim.ModelsShims;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Model files read as 1.20.1 read them, for Forge's model loaders: the raw files of the current resource reload (all
 * of models/, kept as JSON), each parsed when first asked for, and the models of mods made before 1.21.2 once baked.
 * Everything is replaced at each reload.
 */
public final class ModelsLegacyModels {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final String MISSING_JSON = """
            {"textures":{"particle":"missingno","missingno":"missingno"},
             "elements":[{"from":[0,0,0],"to":[16,16,16],"faces":{
               "down":{"uv":[0,0,16,16],"cullface":"down","texture":"#missingno"},
               "up":{"uv":[0,0,16,16],"cullface":"up","texture":"#missingno"},
               "north":{"uv":[0,0,16,16],"cullface":"north","texture":"#missingno"},
               "south":{"uv":[0,0,16,16],"cullface":"south","texture":"#missingno"},
               "west":{"uv":[0,0,16,16],"cullface":"west","texture":"#missingno"},
               "east":{"uv":[0,0,16,16],"cullface":"east","texture":"#missingno"}}}]}""";

    private static volatile Map<Identifier, JsonObject> raw = Map.of();
    private static final Map<Identifier, ModelsUnbakedModel> PARSED = new ConcurrentHashMap<>();
    /** Baked legacy models by model name, for the item models and ModelManager.getModel. */
    private static final Map<Identifier, ModelsBakedModel> BAKED = new ConcurrentHashMap<>();
    private static volatile Set<Identifier> additional = Set.of();

    private ModelsLegacyModels() {}

    /** A new reload: these files, and these models that mods asked for by name. */
    static void reload(Map<Identifier, JsonObject> files, Set<Identifier> extra) {
        raw = files;
        additional = Set.copyOf(extra);
        PARSED.clear();
        BAKED.clear();
        USES.clear();
    }

    static Set<Identifier> additional() {
        return additional;
    }

    /** Whether the model file has a "loader" that one of Forge's model loaders reads. */
    static boolean hasForgeLoader(Identifier id) {
        JsonObject o = raw.get(id);
        if (o == null || !o.has("loader") || !o.get("loader").isJsonPrimitive()) return false;
        Identifier loader = Identifier.tryParse(o.get("loader").getAsString());
        return loader != null && ModelsGeometryLoaders.has(loader);
    }

    /**
     * Whether the model is baked by a Forge loader: its own file names one, or a parent's does. Forge baked a model
     * with the custom geometry of its nearest parent that has one, with the model's own textures.
     */
    static boolean usesForgeLoader(Identifier id) {
        Boolean known = USES.get(id);
        if (known != null) return known;
        boolean uses = false;
        Set<Identifier> seen = new java.util.HashSet<>();
        for (Identifier at = id; at != null && seen.add(at); ) {
            if (hasForgeLoader(at)) {
                uses = true;
                break;
            }
            JsonObject o = raw.get(at);
            at = o != null && o.has("parent") && o.get("parent").isJsonPrimitive() ? Identifier.tryParse(o.get("parent").getAsString()) : null;
        }
        USES.put(id, uses);
        return uses;
    }

    /** Whether the model's parents end in "builtin/entity": the item is drawn by its mod's code. */
    static boolean drawnByCode(Identifier id) {
        Set<Identifier> seen = new java.util.HashSet<>();
        for (Identifier at = id; at != null && seen.add(at); ) {
            JsonObject o = raw.get(at);
            at = o != null && o.has("parent") && o.get("parent").isJsonPrimitive() ? Identifier.tryParse(o.get("parent").getAsString()) : null;
            if (at != null && at.getPath().equals("builtin/entity")) return true;
        }
        return false;
    }

    private static final Map<Identifier, Boolean> USES = new ConcurrentHashMap<>();

    /** The model as 1.20.1 read it, parents not yet linked; null when there is no such file. */
    public static ModelsUnbakedModel get(Identifier id) {
        if (id == null) return null;
        if (id.equals(ModelsShims.MISSING_MODEL)) return PARSED.computeIfAbsent(id, $ -> named(ModelsBlockModel.fromString(MISSING_JSON), id));
        // The markers of generated and block entity item models were models without a file, and with nothing in them.
        if (id.getNamespace().equals("minecraft") && id.getPath().startsWith("builtin/")) {
            return PARSED.computeIfAbsent(id, $ -> named(ModelsBlockModel.fromString("{}"), id));
        }
        ModelsUnbakedModel known = PARSED.get(id);
        if (known != null) return known;
        JsonObject o = raw.get(id);
        if (o == null) return null;
        ModelsUnbakedModel parsed;
        try {
            parsed = named(ModelsBlockModel.GSON.fromJson(o, ModelsBlockModel.class), id);
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Could not read model {} as its mod expects: {}", id, e.toString());
            parsed = get(ModelsShims.MISSING_MODEL);
        }
        ModelsUnbakedModel raced = PARSED.putIfAbsent(id, parsed);
        return raced != null ? raced : parsed;
    }

    /** The model with its parents linked. */
    public static ModelsUnbakedModel resolved(Identifier id) {
        ModelsUnbakedModel m = get(id);
        if (m == null) return null;
        synchronized (m) {
            m.resolveParents(ModelsLegacyModels::get);
        }
        return m;
    }

    private static ModelsBlockModel named(ModelsBlockModel m, Identifier id) {
        m.name = id.toString();
        return m;
    }

    static void baked(Identifier id, ModelsBakedModel model) {
        BAKED.put(id, model);
    }

    public static ModelsBakedModel baked(Identifier id) {
        return BAKED.get(id);
    }

    public static Map<Identifier, ModelsBakedModel> bakedMap() {
        return java.util.Collections.unmodifiableMap(BAKED);
    }
}
