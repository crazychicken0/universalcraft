package net.neoforged.neoforgespi.language;

import org.objectweb.asm.Type;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class ModFileScanData {
    private final Set<AnnotationData> annotations = new LinkedHashSet<>();
    private final Set<ClassData> classes = new LinkedHashSet<>();
    private final List<IModFileInfo> files = new ArrayList<>();

    public Set<ClassData> getClasses() {
        return classes;
    }

    public Set<AnnotationData> getAnnotations() {
        return annotations;
    }

    public Stream<AnnotationData> getAnnotatedBy(Class<? extends Annotation> type, ElementType elementType) {
        Type t = Type.getType(type);
        return annotations.stream().filter(a -> a.targetType() == elementType && a.annotationType().equals(t));
    }

    public void addModFileInfo(IModFileInfo info) {
        files.add(info);
    }

    public List<IModFileInfo> getIModInfoData() {
        return files;
    }

    public record ClassData(Type clazz, Type parent, Set<Type> interfaces) { }

    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz, String memberName, Map<String, Object> annotationData) { }
}
