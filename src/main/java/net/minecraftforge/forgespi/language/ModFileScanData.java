package net.minecraftforge.forgespi.language;

import org.objectweb.asm.Type;

import java.lang.annotation.ElementType;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** The annotations in a mod file's classes, found without loading them. */
public class ModFileScanData {
    private final Set<AnnotationData> annotations = new LinkedHashSet<>();

    public Set<AnnotationData> getAnnotations() {
        return annotations;
    }

    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz, String memberName, Map<String, Object> annotationData) { }
}