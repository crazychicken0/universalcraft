package dev.universalcraft.models;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.universalcraft.shim.ModelsVertices;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.model.CompositeModel;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjModelTest {
    private static final String MESH = """
            mtllib parts.mtl
            o wheel
            v 0 0 0
            v 1 0 0
            v 1 1 0
            v 0 1 0
            vt 0 0.25
            vt 1 0.25
            vt 1 1
            vt 0 1
            vn 0 0 1
            usemtl rim
            f 1/1/1 2/2/1 3/3/1
            usemtl hub
            f -4/1 -3/2 -2/3 -1/4
            """;
    private static final UvMapping UV = new UvMapping() {
        public float getU(float u) { return 0.5F + u * 0.25F; }
        public float getV(float v) { return v * 0.5F; }
    };

    private static JsonObject json() {
        return JsonParser.parseString("""
                {"loader":"neoforge:obj","model":"test:models/block/wheel.obj","flip_v":true}
                """).getAsJsonObject();
    }

    private static Resource resource(String text) {
        return new Resource(null, () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static ResourceProvider files(String obj) {
        return ResourceProvider.fromMap(Map.of(
                Identifier.parse("test:models/block/wheel.obj"), resource(obj),
                Identifier.parse("test:models/block/parts.mtl"), resource("""
                        newmtl rim
                        map_Kd #wood
                        newmtl hub
                        Ka 1 1 1
                        map_Kd #0
                        """)));
    }

    @Test
    void bothLoaderNamesUseTheRegisteredReadersAndCurrentPack() {
        assertSame(CompositeModel.Loader.INSTANCE, ModelsGeometryLoaders.get(Identifier.parse("neoforge:composite")));
        var loader = ModelsGeometryLoaders.get(Identifier.parse("neoforge:obj"));
        assertNotNull(loader);
        assertSame(loader, ModelsGeometryLoaders.get(Identifier.parse("forge:obj")));
        ModelsGeometryLoaders.reload(files(MESH));
        try {
            var model = (ObjModel) loader.read(json(), null);
            assertEquals(2, model.faces().size());
            assertEquals("#wood", model.faces().getFirst().texture());
            assertEquals("#0", model.faces().getLast().texture());
        } finally {
            ModelsGeometryLoaders.reload(ResourceProvider.EMPTY);
        }
    }

    @Test
    void preservesTrianglesQuadsAndMaterialSlotsThroughBlockRotation() {
        var faces = ObjModel.read(json(), files(MESH)).faces();
        var rotation = new Matrix4f().rotationY((float) Math.PI / 2);
        var triangle = faces.getFirst().pack(rotation, rotation.normal(new Matrix3f()), UV);
        assertEquals(0, ModelsVertices.x(triangle, 0), 1e-6);
        assertEquals(1, ModelsVertices.z(triangle, 0), 1e-6);
        assertEquals(1, ModelsVertices.normal(triangle, 0, 0));
        assertEquals(0.5F, ModelsVertices.u(triangle, 0));
        assertEquals(0.375F, ModelsVertices.v(triangle, 0));
        assertEquals(0, ModelsVertices.light(triangle, 0));
        for (int k = 0; k < ModelsVertices.STRIDE; k++) {
            assertEquals(triangle[2 * ModelsVertices.STRIDE + k], triangle[3 * ModelsVertices.STRIDE + k]);
        }

        var quad = faces.getLast().pack(new Matrix4f(), new Matrix3f(), UV);
        assertEquals(0, ModelsVertices.x(quad, 3));
        assertEquals(1, ModelsVertices.y(quad, 3));
        assertEquals(1, ModelsVertices.normal(quad, 3, 2));
        assertEquals(0xF000F0, ModelsVertices.light(quad, 3));
        assertEquals(-1, ModelsVertices.argb(quad, 3));
    }

    @Test
    void malformedIndexReportsTheSourceModel() {
        var error = assertThrows(JsonParseException.class, () -> ObjModel.read(json(), files(MESH + "f 1 2 999\n")));
        assertTrue(error.getMessage().contains("test:models/block/wheel.obj"));
    }
}
