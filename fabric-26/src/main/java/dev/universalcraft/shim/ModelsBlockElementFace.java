package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.ForgeFaceData;

import java.lang.reflect.Type;

/**
 * BlockElementFace of mods made before 1.21.2 (26.4's CuboidFace under the same number is a record without the UV
 * object), with Forge's face data. Mods read and build these with public fields.
 */
public class ModelsBlockElementFace {
    public static final int NO_TINT = -1;
    public final Direction cullForDirection;
    public final int tintIndex;
    public final String texture;
    public final ModelsBlockFaceUV uv;
    private final ForgeFaceData faceData;
    /** The element's data, which a face without its own uses. */
    ForgeFaceData parentData;

    public ModelsBlockElementFace(Direction cullForDirection, int tintIndex, String texture, ModelsBlockFaceUV uv) {
        this(cullForDirection, tintIndex, texture, uv, null);
    }

    public ModelsBlockElementFace(Direction cullForDirection, int tintIndex, String texture, ModelsBlockFaceUV uv, ForgeFaceData faceData) {
        this.cullForDirection = cullForDirection;
        this.tintIndex = tintIndex;
        this.texture = texture;
        this.uv = uv;
        this.faceData = faceData;
    }

    public ForgeFaceData getFaceData() {
        if (faceData != null) return faceData;
        return parentData != null ? parentData : ForgeFaceData.DEFAULT;
    }

    public static class Deserializer implements JsonDeserializer<ModelsBlockElementFace> {
        @Override
        public ModelsBlockElementFace deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = json.getAsJsonObject();
            String cull = GsonHelper.getAsString(o, "cullface", "");
            Direction cullFace = cull.isEmpty() ? null : Direction.byName(cull);
            int tint = GsonHelper.getAsInt(o, "tintindex", NO_TINT);
            String texture = GsonHelper.getAsString(o, "texture");
            ModelsBlockFaceUV uv = context.deserialize(o, ModelsBlockFaceUV.class);
            return new ModelsBlockElementFace(cullFace, tint, texture, uv, ForgeFaceData.read(o.get("forge_data"), null == o.get("forge_data") ? null : ForgeFaceData.DEFAULT));
        }
    }
}
