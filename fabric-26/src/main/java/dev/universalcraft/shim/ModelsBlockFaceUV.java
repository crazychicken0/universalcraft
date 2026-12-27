package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.util.GsonHelper;

import java.lang.reflect.Type;

/**
 * BlockFaceUV of mods made before 1.21.2: a face's texture rectangle in pixels (u0, v0, u1, v1, from 0 to 16) and its
 * rotation in degrees. {@code uvs} is null until the element fills in the default for its face.
 */
public class ModelsBlockFaceUV {
    public float[] uvs;
    public final int rotation;

    public ModelsBlockFaceUV(float[] uvs, int rotation) {
        this.uvs = uvs;
        this.rotation = rotation;
    }

    /** U of a corner, counted from the top left, after the face's rotation. */
    public float getU(int vertex) {
        if (uvs == null) throw new NullPointerException("uvs");
        int i = getShiftedIndex(vertex);
        return uvs[i != 0 && i != 1 ? 2 : 0];
    }

    public float getV(int vertex) {
        if (uvs == null) throw new NullPointerException("uvs");
        int i = getShiftedIndex(vertex);
        return uvs[i != 0 && i != 3 ? 3 : 1];
    }

    private int getShiftedIndex(int vertex) {
        return (vertex + rotation / 90) % 4;
    }

    public int getReverseIndex(int vertex) {
        return (vertex + 4 - rotation / 90) % 4;
    }

    public void setMissingUv(float[] uvs) {
        if (this.uvs == null) this.uvs = uvs;
    }

    /** The "uv" and "rotation" of a face in a model file. */
    public static class Deserializer implements JsonDeserializer<ModelsBlockFaceUV> {
        @Override
        public ModelsBlockFaceUV deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = json.getAsJsonObject();
            float[] uvs = null;
            if (o.has("uv")) {
                var a = GsonHelper.getAsJsonArray(o, "uv");
                if (a.size() != 4) throw new JsonParseException("Expected 4 uv values, found: " + a.size());
                uvs = new float[4];
                for (int i = 0; i < 4; i++) uvs[i] = GsonHelper.convertToFloat(a.get(i), "uv[" + i + "]");
            }
            int rotation = GsonHelper.getAsInt(o, "rotation", 0);
            if (rotation < 0 || rotation % 90 != 0 || rotation / 90 > 3) throw new JsonParseException("Invalid rotation " + rotation + " found, only 0/90/180/270 allowed");
            return new ModelsBlockFaceUV(uvs, rotation);
        }
    }
}
