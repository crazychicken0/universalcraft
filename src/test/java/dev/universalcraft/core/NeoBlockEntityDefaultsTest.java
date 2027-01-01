package dev.universalcraft.core;

import dev.universalcraft.render.ext.ForgeBlockEntity;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;

class NeoBlockEntityDefaultsTest {
    private static final String EXTENSION = "net/neoforged/neoforge/common/extensions/IBlockEntityExtension";
    private static final String DATA = Type.getInternalName(ModelData.class);
    private static final String BASE = Type.getInternalName(Base.class);

    // Equivalent to the game's block entity after the render-data mixin.
    public static class Base implements ForgeBlockEntity {
        public static final ModelData CUSTOM = ModelData.of(new ModelProperty<>(), "custom");

        public Object getRenderData() {
            return getModelData();
        }
    }

    private static byte[] provider(String name, boolean mod, String data) {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE, name,
                null, "java/lang/Object", mod ? new String[] {EXTENSION} : null);
        var get = writer.visitMethod(Opcodes.ACC_PUBLIC, "getModelData", "()L" + data + ";", null, null);
        get.visitCode();
        get.visitFieldInsn(Opcodes.GETSTATIC, mod ? BASE : data, mod ? "CUSTOM" : "EMPTY", "L" + data + ";");
        get.visitInsn(Opcodes.ARETURN);
        get.visitMaxs(0, 0);
        get.visitEnd();
        if (!mod) {
            var refresh = writer.visitMethod(Opcodes.ACC_PUBLIC, "requestModelDataUpdate", "()V", null, null);
            refresh.visitCode();
            refresh.visitInsn(Opcodes.ACONST_NULL);
            refresh.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/Level", "getModelDataManager",
                    "()Lnet/neoforged/neoforge/client/model/data/ModelDataManager;", false);
            refresh.visitInsn(Opcodes.POP);
            refresh.visitInsn(Opcodes.RETURN);
            refresh.visitMaxs(0, 0);
            refresh.visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] tile() {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/Tile", null, BASE, new String[] {"example/Provider"});
        var ctor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, BASE, "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(0, 0);
        ctor.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    @Test
    void modDefaultWinsViaTheRendererAndThroughTheBridge() throws ReflectiveOperationException {
        var library = new HashMap<>(Map.of(EXTENSION + ".class", provider(EXTENSION, false, DATA)));
        NeoCarry.linkBlockEntityModelData(library);
        var loader = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define(byte[] bytes) {
                return defineClass(null, bytes, 0, bytes.length);
            }
        };
        loader.define(library.get(EXTENSION + ".class"));
        loader.define(provider("example/Provider", true, DATA));
        var block = (Base) loader.define(tile()).getConstructor().newInstance();
        assertSame(Base.CUSTOM, block.getRenderData());
        assertSame(Base.CUSTOM, ((ForgeBlockEntity) block).getModelData());
        block.requestModelDataUpdate();
        assertSame(ModelData.EMPTY, new Base().getModelData());
    }

    @Test
    void independentNeoModelDataDoesNotAcquireTheForgeDefaults() {
        byte[] neo = provider(EXTENSION, false, "net/neoforged/neoforge/client/model/data/ModelData");
        var library = new HashMap<>(Map.of(EXTENSION + ".class", neo));
        NeoCarry.linkBlockEntityModelData(library);
        assertSame(neo, library.get(EXTENSION + ".class"));
    }
}
