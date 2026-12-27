package net.minecraftforge.client.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.util.GsonHelper;

/**
 * Forge's extra data for a model element or face ("forge_data" in model files): a colour multiplied into the vertices
 * (0xAARRGGBB), minimum block and sky light (0 to 15), and whether ambient occlusion applies.
 */
public record ForgeFaceData(int color, int blockLight, int skyLight, boolean ambientOcclusion, boolean calculateNormals) {
    public static final ForgeFaceData DEFAULT = new ForgeFaceData(0xFFFFFFFF, 0, 0, true, false);

    public ForgeFaceData(int color, int blockLight, int skyLight, boolean ambientOcclusion) {
        this(color, blockLight, skyLight, ambientOcclusion, false);
    }

    /** Reads "forge_data" of an element or face; {@code fallback} when it is absent. */
    public static ForgeFaceData read(JsonElement json, ForgeFaceData fallback) throws JsonParseException {
        if (json == null || !json.isJsonObject()) return fallback;
        JsonObject o = json.getAsJsonObject();
        int color = fallback.color;
        if (o.has("color")) {
            JsonElement c = o.get("color");
            color = c.getAsJsonPrimitive().isString() ? (int) Long.parseLong(c.getAsString().replace("0x", "").replace("#", ""), 16) : c.getAsInt();
        }
        return new ForgeFaceData(color, GsonHelper.getAsInt(o, "block_light", fallback.blockLight), GsonHelper.getAsInt(o, "sky_light", fallback.skyLight),
                GsonHelper.getAsBoolean(o, "ambient_occlusion", fallback.ambientOcclusion), GsonHelper.getAsBoolean(o, "calculate_normals", fallback.calculateNormals));
    }
}
