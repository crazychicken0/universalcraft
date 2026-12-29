package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The annotated one-argument methods of a mod class, read from the class file. Reflection resolves every signature of a
 * class at once, so one handler for a type this side does not have (a client event) would hide all the others.
 */
final class Members {
    record Handler(MethodHandle handle, boolean isStatic, Class<?> parameter, String signature) { }

    private static final String SIDE_ONLY = "Ldev/universalcraft/legacy/forge/fml/relauncher/SideOnly;";

    static List<Handler> annotated(Class<?> type, Class<?> annotation) {
        String wanted = Type.getDescriptor(annotation);
        List<Handler> found = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            ClassNode node = read(c);
            if (node == null) break;
            for (MethodNode method : node.methods) {
                if (!seen.add(method.name + method.desc) || annotation(method, wanted) == null) continue;
                if (Type.getArgumentTypes(method.desc).length != 1 || otherSide(method)) continue;
                String name = c.getName().replace('$', '.') + "." + method.name;
                boolean isStatic = Modifier.isStatic(method.access);
                try {
                    MethodType signature = MethodType.fromMethodDescriptorString(method.desc, c.getClassLoader());
                    MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(c, MethodHandles.lookup());
                    MethodHandle handle = isStatic ? lookup.findStatic(c, method.name, signature)
                            : lookup.findSpecial(c, method.name, signature, c);
                    found.add(new Handler(handle, isStatic, signature.parameterType(0), method.signature));
                } catch (TypeNotPresentException | LinkageError missing) {
                    Legacy.unsupported("the handler " + name + " (no such type: " + missing.getMessage() + ")");
                } catch (ReflectiveOperationException e) {
                    Legacy.unsupported("the handler " + name + " (" + e.getMessage() + ")");
                }
            }
        }
        return found;
    }

    /** Forge's marks: ours that mods are renamed to are kept at run time, {@code SideOnly} only in the class file. */
    private static AnnotationNode annotation(MethodNode method, String descriptor) {
        for (var list : java.util.Arrays.asList(method.visibleAnnotations, method.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (a.desc.equals(descriptor)) return a;
            }
        }
        return null;
    }
    private static boolean otherSide(MethodNode method) {
        AnnotationNode only = annotation(method, SIDE_ONLY);
        return only != null && only.values != null && only.values.get(1) instanceof String[] value
                && !value[1].equals(Legacy.side() == Side.CLIENT ? "CLIENT" : "SERVER");
    }

    private static ClassNode read(Class<?> type) {
        ClassLoader loader = type.getClassLoader();
        if (loader == null) return null;
        try (InputStream in = loader.getResourceAsStream(type.getName().replace('.', '/') + ".class")) {
            if (in == null) return null;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            return node;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + type.getName(), e);
        }
    }
}
