package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The linkage-relevant shape of a class. Method keys are {@code name + desc}, field keys {@code name:desc}. */
public final class ClassInfo {
    public final String name;
    public final int access;
    public final String superName;
    public final List<String> interfaces;
    /** For a sealed class, the only classes that may extend it; otherwise empty. */
    public final List<String> permitted = new java.util.ArrayList<>();
    public final Map<String, Integer> methods = new HashMap<>();
    public final Map<String, Integer> fields = new HashMap<>();

    public ClassInfo(String name, int access, String superName, List<String> interfaces) {
        this.name = name;
        this.access = access;
        this.superName = superName;
        this.interfaces = interfaces;
    }

    public boolean isInterface() {
        return (access & Opcodes.ACC_INTERFACE) != 0;
    }

    public static ClassInfo read(byte[] bytes) {
        ClassInfo[] out = new ClassInfo[1];
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String sig, String superName, String[] itfs) {
                out[0] = new ClassInfo(name, access, superName, itfs == null ? List.of() : List.of(itfs));
            }

            @Override
            public void visitPermittedSubclass(String name) {
                out[0].permitted.add(name);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                out[0].methods.put(name + desc, access);
                return null;
            }

            @Override
            public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                out[0].fields.put(name + ":" + desc, access);
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return out[0];
    }
}
