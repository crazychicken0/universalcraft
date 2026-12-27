package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;
import java.util.function.Predicate;

/**
 * Drops annotations of game types the target no longer has, such as {@code net.minecraft.MethodsReturnNonnullByDefault}
 * on package-info classes. The game's own annotations only document nullability and the like; nothing reads them at
 * runtime, and the JVM skips annotations whose type is missing. Removing them changes no behaviour and keeps the
 * checker from reporting a missing class. Annotations of other types are kept: loaders and mods do read those.
 */
final class GameAnnotations {
    private GameAnnotations() { }

    /** @param exists whether a class exists where the mod will run */
    static byte[] strip(byte[] bytes, Predicate<String> exists) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        Predicate<AnnotationNode> gone = a -> {
            String type = Type.getType(a.desc).getInternalName();
            return Verifier.isGameName(type) && !exists.test(type);
        };
        int[] removed = {0};
        java.util.function.Consumer<List<AnnotationNode>> clean = list -> {
            if (list != null && list.removeIf(gone)) removed[0]++;
        };
        java.util.function.Consumer<List<? extends AnnotationNode>> cleanTypes = list -> {
            if (list != null && list.removeIf(gone)) removed[0]++;
        };
        clean.accept(node.visibleAnnotations);
        clean.accept(node.invisibleAnnotations);
        cleanTypes.accept(node.visibleTypeAnnotations);
        cleanTypes.accept(node.invisibleTypeAnnotations);
        for (FieldNode f : node.fields) {
            clean.accept(f.visibleAnnotations);
            clean.accept(f.invisibleAnnotations);
            cleanTypes.accept(f.visibleTypeAnnotations);
            cleanTypes.accept(f.invisibleTypeAnnotations);
        }
        for (MethodNode m : node.methods) {
            clean.accept(m.visibleAnnotations);
            clean.accept(m.invisibleAnnotations);
            cleanTypes.accept(m.visibleTypeAnnotations);
            cleanTypes.accept(m.invisibleTypeAnnotations);
            for (List<AnnotationNode>[] params : List.of(nullToEmpty(m.visibleParameterAnnotations), nullToEmpty(m.invisibleParameterAnnotations))) {
                for (List<AnnotationNode> p : params) clean.accept(p);
            }
        }
        if (removed[0] == 0) return bytes;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    @SuppressWarnings("unchecked")
    private static List<AnnotationNode>[] nullToEmpty(List<AnnotationNode>[] a) {
        return a == null ? new List[0] : a;
    }
}
