package dev.universalcraft.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.MatrixUtil;
import com.mojang.math.Transformation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Type;
import java.util.Map;

/**
 * Transformation as mods made before 1.21.2 used it, with Forge's additions (rules in models26.rules). 26.4 keeps the
 * class; what changed is that its matrix is read-only, its vectors and rotations are read-only views, and identity is a
 * field.
 */
public final class ModelsTransformations {
    private ModelsTransformations() {}

    public static Transformation identity() {
        return Transformation.IDENTITY;
    }

    public static boolean isIdentity(Transformation t) {
        return t.equals(Transformation.IDENTITY) || MatrixUtil.isIdentity(t.getMatrix());
    }

    /** getMatrix() gave the matrix itself, which callers then only read; a copy keeps 26.4's from being changed. */
    public static Matrix4f getMatrix(Transformation t) {
        return t.getMatrixCopy();
    }

    public static Transformation create(Vector3f translation, Quaternionf left, Vector3f scale, Quaternionf right) {
        return new Transformation(translation, left, scale, right);
    }

    /** Forge's: the side a side becomes under this transformation. */
    public static Direction rotateTransform(Transformation t, Direction side) {
        return Direction.rotate(t.getMatrix(), side);
    }

    /** Forge's: the same transformation about {@code origin} instead of about the corner. */
    public static Transformation applyOrigin(Transformation t, Vector3f origin) {
        if (isIdentity(t)) return Transformation.IDENTITY;
        Matrix4f m = new Matrix4f().translation(origin).mul(t.getMatrix()).translate(-origin.x(), -origin.y(), -origin.z());
        return new Transformation(m);
    }

    /** Forge's PoseStack.pushTransformation: a new pose, multiplied by the transformation. */
    public static void pushTransformation(PoseStack stack, Transformation t) {
        stack.pushPose();
        stack.mulPose(t);
    }

    /**
     * Forge's "transform" of a model file: "identity", a matrix of 3 or 4 rows, or an object of "translation",
     * "rotation" (or "left_rotation"), "scale", "post_rotation" (or "right_rotation") and "origin".
     */
    public static class Deserializer implements JsonDeserializer<Transformation> {
        private static final Vector3f CENTER = new Vector3f(0.5F), CORNER = new Vector3f(), OPPOSING_CORNER = new Vector3f(1.0F);

        @Override
        public Transformation deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            if (json.isJsonPrimitive() && json.getAsString().equals("identity")) return Transformation.IDENTITY;
            if (json.isJsonArray()) return new Transformation(matrix(json.getAsJsonArray()));
            if (!json.isJsonObject()) throw new JsonParseException("transformation: expected array or object, got: " + json);
            JsonObject o = json.getAsJsonObject().deepCopy();
            if (o.has("matrix")) {
                Transformation t = new Transformation(matrix(o.getAsJsonArray("matrix")));
                o.remove("matrix");
                if (!o.isEmpty()) throw new JsonParseException("transformation: can't combine matrix and other keys");
                return t;
            }
            Vector3f translation = o.has("translation") ? vector(o.remove("translation")) : new Vector3f();
            Quaternionf left = o.has("rotation") ? rotation(o.remove("rotation")) : o.has("left_rotation") ? rotation(o.remove("left_rotation")) : new Quaternionf();
            Vector3f scale = o.has("scale") ? scale(o.remove("scale")) : new Vector3f(1.0F);
            Quaternionf right = o.has("post_rotation") ? rotation(o.remove("post_rotation")) : o.has("right_rotation") ? rotation(o.remove("right_rotation")) : new Quaternionf();
            Vector3f origin = o.has("origin") ? origin(o.remove("origin")) : OPPOSING_CORNER;
            if (!o.isEmpty()) throw new JsonParseException("transformation: can not have keys: " + o.keySet());
            return applyOrigin(new Transformation(translation, left, scale, right), origin);
        }

        private static Matrix4f matrix(JsonArray a) {
            if (a.size() != 3 && a.size() != 4) throw new JsonParseException("Matrix: expected an array of length 3 or 4, got: " + a.size());
            Matrix4f m = new Matrix4f();
            for (int row = 0; row < a.size(); row++) {
                JsonArray r = a.get(row).getAsJsonArray();
                if (r.size() != 4) throw new JsonParseException("Matrix row: expected an array of length 4, got: " + r.size());
                for (int col = 0; col < 4; col++) m.setRowColumn(row, col, r.get(col).getAsFloat());
            }
            return m;
        }

        private static Vector3f vector(JsonElement e) {
            JsonArray a = e.getAsJsonArray();
            if (a.size() != 3) throw new JsonParseException("Expected 3 values, got: " + a.size());
            return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
        }

        private static Vector3f scale(JsonElement e) {
            if (e.isJsonPrimitive()) return new Vector3f(e.getAsFloat());
            return vector(e);
        }

        private static Vector3f origin(JsonElement e) {
            if (e.isJsonPrimitive()) {
                return switch (e.getAsString()) {
                    case "center" -> CENTER;
                    case "corner" -> CORNER;
                    case "opposing-corner" -> OPPOSING_CORNER;
                    default -> throw new JsonParseException("Origin: expected one of 'center', 'corner', 'opposing-corner', got: " + e);
                };
            }
            return vector(e);
        }

        private static Quaternionf rotation(JsonElement e) {
            if (e.isJsonArray()) {
                JsonArray a = e.getAsJsonArray();
                if (a.size() > 0 && a.get(0).isJsonObject()) {
                    Quaternionf q = new Quaternionf();
                    for (JsonElement x : a) q.mul(axisAngle(x.getAsJsonObject()));
                    return q;
                }
                if (a.size() == 4) return new Quaternionf(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat());
                if (a.size() == 3) {
                    return new Quaternionf().rotationXYZ(a.get(0).getAsFloat() * Mth.DEG_TO_RAD, a.get(1).getAsFloat() * Mth.DEG_TO_RAD,
                            a.get(2).getAsFloat() * Mth.DEG_TO_RAD);
                }
                throw new JsonParseException("Rotation: expected array of 3 or 4 values or of objects, got: " + e);
            }
            if (e.isJsonObject()) return axisAngle(e.getAsJsonObject());
            throw new JsonParseException("Rotation: expected array or object, got: " + e);
        }

        private static Quaternionf axisAngle(JsonObject o) {
            if (o.size() != 1) throw new JsonParseException("Axis rotation: expected single axis object, got: " + o);
            Map.Entry<String, JsonElement> e = o.entrySet().iterator().next();
            float a = e.getValue().getAsFloat() * Mth.DEG_TO_RAD;
            return switch (e.getKey()) {
                case "x" -> new Quaternionf().rotationX(a);
                case "y" -> new Quaternionf().rotationY(a);
                case "z" -> new Quaternionf().rotationZ(a);
                default -> throw new JsonParseException("Axis rotation: expected single axis key, got: " + e.getKey());
            };
        }
    }
}
