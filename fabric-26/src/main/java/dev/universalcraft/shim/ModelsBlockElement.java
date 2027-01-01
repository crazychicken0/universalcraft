package dev.universalcraft.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.ForgeFaceData;
import org.joml.Vector3f;

import java.lang.reflect.Type;
import java.util.EnumMap;
import java.util.Map;

/**
 * BlockElement of mods made before 1.21.2 (26.4's CuboidModelElement is a record of other parts): a box from
 * {@code from} to {@code to} in pixels, its faces, an optional rotation, and Forge's element data.
 */
public class ModelsBlockElement {
    public final Vector3f from;
    public final Vector3f to;
    public final Map<Direction, ModelsBlockElementFace> faces;
    // Not final: older mods (Supplementaries' awning models) turn an element by writing this field, as Forge allowed.
    public ModelsBlockElementRotation rotation;
    public final boolean shade;
    private final ForgeFaceData faceData;

    public ModelsBlockElement(Vector3f from, Vector3f to, Map<Direction, ModelsBlockElementFace> faces, ModelsBlockElementRotation rotation, boolean shade) {
        this(from, to, faces, rotation, shade, ForgeFaceData.DEFAULT);
    }

    public ModelsBlockElement(Vector3f from, Vector3f to, Map<Direction, ModelsBlockElementFace> faces, ModelsBlockElementRotation rotation, boolean shade, ForgeFaceData faceData) {
        this.from = from;
        this.to = to;
        this.faces = faces;
        this.rotation = rotation;
        this.shade = shade;
        this.faceData = faceData;
        fillUvs();
    }

    private void fillUvs() {
        for (Map.Entry<Direction, ModelsBlockElementFace> e : faces.entrySet()) {
            e.getValue().uv.setMissingUv(uvsByFace(e.getKey()));
            e.getValue().parentData = faceData;
        }
    }

    /** The texture rectangle a face shows when its "uv" is left out: the part of the block the face covers. */
    public float[] uvsByFace(Direction face) {
        return switch (face) {
            case DOWN -> new float[] {from.x(), 16.0F - to.z(), to.x(), 16.0F - from.z()};
            case UP -> new float[] {from.x(), from.z(), to.x(), to.z()};
            case NORTH -> new float[] {16.0F - to.x(), 16.0F - to.y(), 16.0F - from.x(), 16.0F - from.y()};
            case SOUTH -> new float[] {from.x(), 16.0F - to.y(), to.x(), 16.0F - from.y()};
            case WEST -> new float[] {from.z(), 16.0F - to.y(), to.z(), 16.0F - from.y()};
            case EAST -> new float[] {16.0F - to.z(), 16.0F - to.y(), 16.0F - from.z(), 16.0F - from.y()};
        };
    }

    public ForgeFaceData getFaceData() {
        return faceData;
    }

    public static class Deserializer implements JsonDeserializer<ModelsBlockElement> {
        @Override
        public ModelsBlockElement deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = json.getAsJsonObject();
            Vector3f from = vector(o, "from"), to = vector(o, "to");
            ModelsBlockElementRotation rotation = rotation(o);
            Map<Direction, ModelsBlockElementFace> faces = new EnumMap<>(Direction.class);
            for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(o, "faces").entrySet()) {
                Direction d = Direction.byName(e.getKey());
                if (d == null) throw new JsonParseException("Unknown facing: " + e.getKey());
                faces.put(d, context.deserialize(e.getValue(), ModelsBlockElementFace.class));
            }
            if (faces.isEmpty()) throw new JsonParseException("Expected between 1 and 6 unique faces, got 0");
            boolean shade = GsonHelper.getAsBoolean(o, "shade", true);
            ForgeFaceData data = ForgeFaceData.read(o.get("forge_data"), ForgeFaceData.DEFAULT);
            // Since 1.21.2 elements may glow; Forge's data said the same with minimum light.
            int glow = GsonHelper.getAsInt(o, "light_emission", 0);
            if (glow > 0 && !o.has("forge_data")) data = new ForgeFaceData(0xFFFFFFFF, glow, glow, true, false);
            return new ModelsBlockElement(from, to, faces, rotation, shade, data);
        }

        private static ModelsBlockElementRotation rotation(JsonObject o) {
            if (!o.has("rotation")) return null;
            JsonObject r = GsonHelper.getAsJsonObject(o, "rotation");
            Vector3f origin = vector(r, "origin").mul(0.0625F);
            if (!r.has("axis")) {
                // The game's own files of 26.4 may give an angle per axis; one axis is what the old element can hold.
                Direction.Axis only = null;
                float angle = 0;
                for (Direction.Axis a : Direction.Axis.values()) {
                    float v = GsonHelper.getAsFloat(r, a.getName(), 0.0F);
                    if (v == 0.0F) continue;
                    if (only != null) throw new JsonParseException("Rotation about several axes cannot be read by models made before 1.21.2");
                    only = a;
                    angle = v;
                }
                return only == null ? null : new ModelsBlockElementRotation(origin, only, angle, GsonHelper.getAsBoolean(r, "rescale", false));
            }
            Direction.Axis axis = Direction.Axis.byName(GsonHelper.getAsString(r, "axis"));
            if (axis == null) throw new JsonParseException("Invalid rotation axis: " + GsonHelper.getAsString(r, "axis"));
            float angle = GsonHelper.getAsFloat(r, "angle");
            return new ModelsBlockElementRotation(origin, axis, angle, GsonHelper.getAsBoolean(r, "rescale", false));
        }

        private static Vector3f vector(JsonObject o, String name) {
            JsonArray a = GsonHelper.getAsJsonArray(o, name);
            if (a.size() != 3) throw new JsonParseException("Expected 3 " + name + " values, found: " + a.size());
            return new Vector3f(GsonHelper.convertToFloat(a.get(0), name + "[0]"), GsonHelper.convertToFloat(a.get(1), name + "[1]"),
                    GsonHelper.convertToFloat(a.get(2), name + "[2]"));
        }
    }
}
