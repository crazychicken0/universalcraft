package dev.universalcraft.shim;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.ForgeFaceData;
import net.minecraftforge.client.model.QuadTransformers;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * FaceBakery of mods made before 1.21.2, with Forge's additions: turns one face of an element into a quad of old vertex
 * data. Two things follow 26.4 rather than 1.20.1, because the textures are 26.4's: sprites are not shrunk towards their
 * centre (26.4 pads its atlases instead), and textures locked to the world ("uvlock") turn as 26.4 turns them, with the
 * face matrices of its BlockModelRotation, so a rotated block looks the same as one 26.4 bakes itself.
 */
public class ModelsFaceBakery {
    public static final int VERTEX_INT_SIZE = 8;
    public static final int VERTEX_COUNT = 4;
    public static final int COLOR_INDEX = 3;
    public static final int UV_INDEX = 4;
    private static final float RESCALE_22_5 = 1.0F / (float) Math.cos(Math.PI / 8) - 1.0F;
    private static final float RESCALE_45 = 1.0F / (float) Math.cos(Math.PI / 4) - 1.0F;

    public ModelsFaceBakery() {
    }

    public ModelsBakedQuad bakeQuad(Vector3f from, Vector3f to, ModelsBlockElementFace face, TextureAtlasSprite sprite, Direction facing,
                                    ModelsModelState state, ModelsBlockElementRotation rotation, boolean shade, Identifier name) {
        Matrix4fc uvLock = state.isUvLocked() ? uvLockMatrix(state, facing, name) : null;
        int[] vertices = makeVertices(face.uv, sprite, facing, setupShape(from, to), state.transformation(), rotation, shade, uvLock);
        Direction direction = calculateFacing(vertices);
        if (rotation == null) recalculateWinding(vertices, direction);
        fillNormal(vertices);
        ForgeFaceData data = face.getFaceData();
        ModelsBakedQuad quad = new ModelsBakedQuad(vertices, face.tintIndex, direction, sprite, shade, data.ambientOcclusion());
        if (!ForgeFaceData.DEFAULT.equals(data)) {
            QuadTransformers.applyingLightmap(data.blockLight(), data.skyLight()).processInPlace(quad);
            QuadTransformers.applyingColor(data.color()).processInPlace(quad);
        }
        return quad;
    }

    /**
     * Turns a face's texture rectangle so the texture stays put in the world under {@code rotation}. Done with 26.4's
     * face matrix for that rotation; a result that a rectangle and quarter turn cannot hold keeps the corners nearest.
     */
    public static ModelsBlockFaceUV recomputeUVs(ModelsBlockFaceUV uv, Direction facing, Transformation rotation, Identifier name) {
        Matrix4fc m = uvLockMatrix(ModelsModelState.of(rotation, true), facing, name);
        if (m == null) return uv;
        float[][] c = new float[4][];
        for (int i = 0; i < 4; i++) c[i] = turn(m, uv.getU(i) / 16.0F, uv.getV(i) / 16.0F);
        for (int k = 0; k < 4; k++) {
            float[] a = c[(4 - k) % 4], b = c[(6 - k) % 4], c1 = c[(5 - k) % 4], c3 = c[(7 - k) % 4];
            // Vertex with shifted index 1 has (u0, v1), 3 has (u1, v0).
            if (near(c1[0], a[0]) && near(c1[1], b[1]) && near(c3[0], b[0]) && near(c3[1], a[1])) {
                return new ModelsBlockFaceUV(new float[] {a[0] * 16, a[1] * 16, b[0] * 16, b[1] * 16}, k * 90);
            }
        }
        return new ModelsBlockFaceUV(new float[] {c[0][0] * 16, c[0][1] * 16, c[2][0] * 16, c[2][1] * 16}, 0);
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 1.0E-4F;
    }

    private static float[] turn(Matrix4fc m, float u, float v) {
        Vector3f p = m.transformPosition(new Vector3f(u - 0.5F, v - 0.5F, 0.0F));
        return new float[] {p.x + 0.5F, p.y + 0.5F};
    }

    /** 26.4's texture turn for a face under a locked rotation, or null when none applies. */
    static Matrix4fc uvLockMatrix(ModelsModelState state, Direction facing, Identifier name) {
        if (state instanceof ModelsModelStates.From26 s) {
            Matrix4fc m = s.state().inverseFaceTransformation(facing);
            return m == ModelState.NO_TRANSFORM ? null : m;
        }
        Matrix4fc want = state.transformation().getMatrix();
        for (OctahedralGroup g : OctahedralGroup.values()) {
            BlockModelRotation r = BlockModelRotation.get(g);
            if (r.transformation().getMatrix().equals(want, 1.0E-4F)) return r.withUvLock().inverseFaceTransformation(facing);
        }
        ModelsModelStates.warnUnlockable(name);
        return null;
    }

    public int[] makeVertices(ModelsBlockFaceUV uv, TextureAtlasSprite sprite, Direction facing, float[] shape, Transformation transform,
                              ModelsBlockElementRotation rotation, boolean shade) {
        return makeVertices(uv, sprite, facing, shape, transform, rotation, shade, null);
    }

    private int[] makeVertices(ModelsBlockFaceUV uv, TextureAtlasSprite sprite, Direction facing, float[] shape, Transformation transform,
                               ModelsBlockElementRotation rotation, boolean shade, Matrix4fc uvLock) {
        int[] out = new int[VERTEX_INT_SIZE * VERTEX_COUNT];
        Vector3f from = new Vector3f(shape[4], shape[0], shape[2]), to = new Vector3f(shape[5], shape[1], shape[3]);
        FaceInfo info = FaceInfo.fromFacing(facing);
        for (int i = 0; i < VERTEX_COUNT; i++) {
            Vector3f pos = info.getVertexInfo(i).select(from, to);
            applyElementRotation(pos, rotation);
            applyModelRotation(pos, transform);
            float u = uv.getU(i) / 16.0F, v = uv.getV(i) / 16.0F;
            if (uvLock != null) {
                float[] t = turn(uvLock, u, v);
                u = t[0];
                v = t[1];
            }
            int k = i * VERTEX_INT_SIZE;
            out[k] = Float.floatToRawIntBits(pos.x());
            out[k + 1] = Float.floatToRawIntBits(pos.y());
            out[k + 2] = Float.floatToRawIntBits(pos.z());
            out[k + 3] = -1;
            out[k + 4] = Float.floatToRawIntBits(sprite.getU(u));
            out[k + 5] = Float.floatToRawIntBits(sprite.getV(v));
        }
        return out;
    }

    /** The box in block units, indexed by the 3D data value of the face each bound lies on. */
    public float[] setupShape(Vector3f from, Vector3f to) {
        float[] shape = new float[6];
        shape[Direction.WEST.get3DDataValue()] = from.x() / 16.0F;
        shape[Direction.DOWN.get3DDataValue()] = from.y() / 16.0F;
        shape[Direction.NORTH.get3DDataValue()] = from.z() / 16.0F;
        shape[Direction.EAST.get3DDataValue()] = to.x() / 16.0F;
        shape[Direction.UP.get3DDataValue()] = to.y() / 16.0F;
        shape[Direction.SOUTH.get3DDataValue()] = to.z() / 16.0F;
        return shape;
    }

    private static void applyElementRotation(Vector3f pos, ModelsBlockElementRotation rotation) {
        if (rotation == null) return;
        Vector3f axis, scale;
        switch (rotation.axis()) {
            case X -> {
                axis = new Vector3f(1, 0, 0);
                scale = new Vector3f(0, 1, 1);
            }
            case Y -> {
                axis = new Vector3f(0, 1, 0);
                scale = new Vector3f(1, 0, 1);
            }
            default -> {
                axis = new Vector3f(0, 0, 1);
                scale = new Vector3f(1, 1, 0);
            }
        }
        Quaternionf q = new Quaternionf().rotationAxis(rotation.angle() * Mth.DEG_TO_RAD, axis);
        if (rotation.rescale()) {
            scale.mul(Math.abs(rotation.angle()) == 22.5F ? RESCALE_22_5 : RESCALE_45);
            scale.add(1, 1, 1);
        } else {
            scale.set(1, 1, 1);
        }
        rotateVertexBy(pos, new Vector3f(rotation.origin()), new Matrix4f().rotation(q), scale);
    }

    private static void applyModelRotation(Vector3f pos, Transformation transform) {
        if (transform == null || transform.equals(Transformation.IDENTITY)) return;
        rotateVertexBy(pos, new Vector3f(0.5F, 0.5F, 0.5F), transform.getMatrix(), new Vector3f(1, 1, 1));
    }

    private static void rotateVertexBy(Vector3f pos, Vector3f origin, Matrix4fc m, Vector3f scale) {
        Vector4f v = m.transform(new Vector4f(pos.x() - origin.x(), pos.y() - origin.y(), pos.z() - origin.z(), 1.0F));
        v.mul(scale.x(), scale.y(), scale.z(), 1.0F);
        pos.set(v.x() + origin.x(), v.y() + origin.y(), v.z() + origin.z());
    }

    public static Direction calculateFacing(int[] v) {
        Vector3f a = pos(v, 0), b = pos(v, 1), c = pos(v, 2);
        Vector3f n = new Vector3f(c).sub(b).cross(new Vector3f(a).sub(b)).normalize();
        if (!n.isFinite()) return Direction.UP;
        Direction best = null;
        float most = 0.0F;
        for (Direction d : Direction.values()) {
            float dot = n.dot(d.getUnitVec3f());
            if (dot >= 0.0F && dot > most) {
                most = dot;
                best = d;
            }
        }
        return best == null ? Direction.UP : best;
    }

    private static Vector3f pos(int[] v, int vertex) {
        return new Vector3f(ModelsVertices.x(v, vertex), ModelsVertices.y(v, vertex), ModelsVertices.z(v, vertex));
    }

    /** Orders the vertices as the face's corners run, so that the first is the one the game expects first. */
    public void recalculateWinding(int[] v, Direction direction) {
        int[] old = v.clone();
        Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE);
        for (int i = 0; i < 4; i++) {
            Vector3f p = pos(old, i);
            min.min(p);
            max.max(p);
        }
        FaceInfo info = FaceInfo.fromFacing(direction);
        for (int i = 0; i < 4; i++) {
            Vector3f want = info.getVertexInfo(i).select(min, max);
            for (int j = 0; j < 4; j++) {
                Vector3f have = pos(old, j);
                if (Mth.equal(want.x(), have.x()) && Mth.equal(want.y(), have.y()) && Mth.equal(want.z(), have.z())) {
                    int k = i * VERTEX_INT_SIZE, l = j * VERTEX_INT_SIZE;
                    v[k] = Float.floatToRawIntBits(want.x());
                    v[k + 1] = Float.floatToRawIntBits(want.y());
                    v[k + 2] = Float.floatToRawIntBits(want.z());
                    v[k + 4] = old[l + 4];
                    v[k + 5] = old[l + 5];
                    break;
                }
            }
        }
    }

    /** Forge's: every vertex gets the face normal, from the diagonals. */
    public static void fillNormal(int[] v) {
        Vector3f d1 = pos(v, 3).sub(pos(v, 1)), d2 = pos(v, 2).sub(pos(v, 0));
        d2.cross(d1).normalize();
        int n = ModelsVertices.packNormal(d2.x(), d2.y(), d2.z());
        for (int i = 0; i < 4; i++) v[i * VERTEX_INT_SIZE + ModelsVertices.NORMAL] = n;
    }
}
