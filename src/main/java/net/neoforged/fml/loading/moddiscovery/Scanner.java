package net.neoforged.fml.loading.moddiscovery;

import net.neoforged.fml.loading.modscan.ModAnnotation;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Not part of NeoForge under this name: finds the annotations in a mod's classes without loading them. */
final class Scanner {
    private Scanner() {
    }

    static ModFileScanData scan(List<Path> roots, ModFileInfo info) {
        ModFileScanData out = new ModFileScanData();
        out.addModFileInfo(info);
        for (Path root : roots) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path p : files.filter(p -> p.toString().endsWith(".class")).sorted().toList()) scan(Files.readAllBytes(p), out);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return out;
    }

    private static void scan(byte[] bytes, ModFileScanData out) {
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        if (c.superName == null) return;
        Type self = Type.getObjectType(c.name);
        out.getClasses().add(new ModFileScanData.ClassData(self, Type.getObjectType(c.superName),
                c.interfaces.stream().map(Type::getObjectType).collect(Collectors.toSet())));
        add(out, c.visibleAnnotations, ElementType.TYPE, self, self.getClassName());
        add(out, c.invisibleAnnotations, ElementType.TYPE, self, self.getClassName());
        for (FieldNode f : c.fields) {
            add(out, f.visibleAnnotations, ElementType.FIELD, self, f.name);
            add(out, f.invisibleAnnotations, ElementType.FIELD, self, f.name);
        }
        for (MethodNode m : c.methods) {
            add(out, m.visibleAnnotations, ElementType.METHOD, self, m.name + m.desc);
            add(out, m.invisibleAnnotations, ElementType.METHOD, self, m.name + m.desc);
        }
    }

    private static void add(ModFileScanData out, List<AnnotationNode> annotations, ElementType kind, Type self, String member) {
        if (annotations == null) return;
        for (AnnotationNode a : annotations) out.getAnnotations().add(new ModFileScanData.AnnotationData(Type.getType(a.desc), kind, self, member, values(a)));
    }

    private static Map<String, Object> values(AnnotationNode a) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) out.put((String) a.values.get(i), value(a.values.get(i + 1)));
        return out;
    }

    private static Object value(Object v) {
        if (v instanceof String[] e) return new ModAnnotation.EnumHolder(e[0], e[1]);
        if (v instanceof AnnotationNode a) return values(a);
        if (v instanceof List<?> l) return l.stream().map(Scanner::value).toList();
        return v;
    }
}
