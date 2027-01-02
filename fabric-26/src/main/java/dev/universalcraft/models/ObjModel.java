package dev.universalcraft.models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsFaceBakery;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsSimpleBakedModel;
import dev.universalcraft.shim.ModelsVertices;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import org.joml.Matrix3fc;
import org.joml.Matrix4fc;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Static textured Wavefront meshes used by Forge and NeoForge models. Material slots are resolved at bake
 * time so that a child JSON can use its own textures for the parent's mesh. */
record ObjModel(List<Face> faces, boolean shade) implements IUnbakedGeometry<ObjModel> {
    private record Vertex(Vector3f position, Vector2f uv, Vector3f normal) {}
    private record Material(String texture, int light) {}

    record Face(String group, String texture, int light, Vertex[] vertices) {
        int[] pack(Matrix4fc transform, Matrix3fc normals, UvMapping sprite) {
            int[] data = new int[4 * ModelsVertices.STRIDE];
            // The model transform turns about the block centre. Repeat a triangle's final vertex
            // so that the game's second triangle is degenerate and the first keeps its winding.
            for (int i = 0; i < 4; i++) {
                Vertex vertex = vertices[Math.min(i, vertices.length - 1)];
                Vector3f p = new Vector3f(vertex.position).sub(0.5F, 0.5F, 0.5F);
                transform.transformPosition(p).add(0.5F, 0.5F, 0.5F);
                int k = i * ModelsVertices.STRIDE;
                data[k] = Float.floatToRawIntBits(p.x);
                data[k + 1] = Float.floatToRawIntBits(p.y);
                data[k + 2] = Float.floatToRawIntBits(p.z);
                data[k + ModelsVertices.COLOR] = -1;
                data[k + ModelsVertices.UV0] = Float.floatToRawIntBits(sprite.getU(vertex.uv.x));
                data[k + ModelsVertices.UV0 + 1] = Float.floatToRawIntBits(sprite.getV(vertex.uv.y));
                data[k + ModelsVertices.UV2] = light;
                if (vertex.normal != null) {
                    Vector3f n = normals.transform(new Vector3f(vertex.normal)).normalize();
                    data[k + ModelsVertices.NORMAL] = ModelsVertices.packNormal(n.x, n.y, n.z);
                }
            }
            if (!ModelsVertices.hasNormal(data, 0)) ModelsFaceBakery.fillNormal(data);
            return data;
        }
    }

    static ObjModel read(JsonObject json, ResourceProvider resources) {
        Identifier id = Identifier.parse(GsonHelper.getAsString(json, "model"));
        boolean flipV = GsonHelper.getAsBoolean(json, "flip_v", false);
        boolean emissive = GsonHelper.getAsBoolean(json, "emissive_ambient", true);
        List<Vector3f> positions = new ArrayList<>(), normals = new ArrayList<>();
        List<Vector2f> uvs = new ArrayList<>();
        Map<String, Material> materials = new HashMap<>();
        List<Face> faces = new ArrayList<>();
        String group = "", material = "";
        int lineNumber = 0;
        try (var reader = resources.openAsReader(id)) {
            for (String line; (line = reader.readLine()) != null; ) {
                lineNumber++;
                String[] t = line.strip().split("\\s+");
                switch (t[0]) {
                    case "mtllib" -> {
                        String path = id.getPath();
                        Identifier library = t[1].contains(":") ? Identifier.parse(t[1])
                                : id.withPath(path.substring(0, path.lastIndexOf('/') + 1) + t[1]);
                        readMaterials(library, resources, materials);
                    }
                    case "usemtl" -> material = t[1];
                    case "o", "g" -> group = t.length > 1 ? t[1] : "";
                    case "v" -> positions.add(vector(t));
                    case "vn" -> normals.add(vector(t));
                    case "vt" -> {
                        float v = number(t[2]);
                        uvs.add(new Vector2f(number(t[1]), flipV ? 1 - v : v));
                    }
                    case "f" -> {
                        if (t.length < 4 || t.length > 5) throw new JsonParseException("Expected a triangle or quad");
                        Vertex[] vertices = new Vertex[t.length - 1];
                        for (int i = 1; i < t.length; i++) {
                            String[] indices = t[i].split("/");
                            var pos = at(positions, indices[0]);
                            var uv = indices.length > 1 && !indices[1].isEmpty() ? at(uvs, indices[1]) : new Vector2f();
                            var normal = indices.length > 2 ? at(normals, indices[2]) : null;
                            vertices[i - 1] = new Vertex(pos, uv, normal);
                        }
                        // Faces without a material are not drawn, as in Forge: exporters leave helper shapes behind.
                        Material m = materials.get(material);
                        if (m != null) faces.add(new Face(group, m.texture, emissive ? m.light : 0, vertices));
                    }
                }
            }
            if (faces.isEmpty()) throw new JsonParseException("No faces");
        } catch (IOException | RuntimeException e) {
            throw new JsonParseException("Cannot read OBJ " + id + " at line " + lineNumber + ": " + e.getMessage(), e);
        }
        return new ObjModel(List.copyOf(faces), GsonHelper.getAsBoolean(json, "shade_quads", true));
    }

    private static void readMaterials(Identifier id, ResourceProvider resources, Map<String, Material> materials) throws IOException {
        try (var reader = resources.openAsReader(id)) {
            String name = "";
            for (String line; (line = reader.readLine()) != null; ) {
                String[] t = line.strip().split("\\s+");
                switch (t[0]) {
                    case "newmtl" -> {
                        name = t[1];
                        materials.put(name, new Material("#particle", 0));
                    }
                    case "map_Kd" -> materials.put(name, new Material(t[1], materials.get(name).light));
                    case "Ka" -> {
                        float ambient = (number(t[1]) + number(t[2]) + number(t[3])) / 3;
                        int level = Math.clamp(Math.round(ambient * 15), 0, 15);
                        materials.put(name, new Material(materials.get(name).texture, level << 4 | level << 20));
                    }
                }
            }
        }
    }

    private static Vector3f vector(String[] t) {
        return new Vector3f(number(t[1]), number(t[2]), number(t[3]));
    }

    private static float number(String value) {
        float n = Float.parseFloat(value);
        if (!Float.isFinite(n)) throw new JsonParseException("Non-finite coordinate " + value);
        return n;
    }

    /** Positive OBJ indices are one-based, negative indices count back from the entries read so far. */
    private static <T> T at(List<T> values, String index) {
        int n = Integer.parseInt(index);
        return values.get(n < 0 ? values.size() + n : n - 1);
    }

    @Override
    public ModelsBakedModel bake(IGeometryBakingContext context, ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites,
                                 ModelsModelState state, ModelsItemOverrides overrides, Identifier location) {
        var out = new ModelsSimpleBakedModel.Builder(context.useAmbientOcclusion(), context.useBlockLight(),
                context.isGui3d(), context.getTransforms(), overrides);
        var transform = state.transformation().getMatrix();
        var normals = transform.normal(new org.joml.Matrix3f());
        Map<String, TextureAtlasSprite> textures = new HashMap<>();
        TextureAtlasSprite first = null;
        for (Face face : faces) {
            if (!context.isComponentVisible(face.group, true)) continue;
            TextureAtlasSprite sprite = textures.computeIfAbsent(face.texture, name -> sprites.apply(name.startsWith("#")
                    ? context.getMaterial(name.substring(1)) : new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.parse(name))));
            if (first == null) first = sprite;
            int[] vertices = face.pack(transform, normals, sprite);
            out.addUnculledFace(new ModelsBakedQuad(vertices, -1, ModelsFaceBakery.calculateFacing(vertices), sprite, shade));
        }
        out.particle(first == null || context.hasMaterial("particle") ? sprites.apply(context.getMaterial("particle")) : first);
        return out.build(context.getRenderType(context.getRenderTypeHint()));
    }
}
