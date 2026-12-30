package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.forge.RegistryValues;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** 26.4 made StructureProcessor an interface; old processors still need a class for their superclass. */
public abstract class W26StructureProcessor implements StructureProcessor {
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<? extends StructureProcessor> codec() {
        Method getType = findLegacyTypeGetter(getClass());
        if (getType == null) return (MapCodec) MapCodec.assumeMapUnsafe(Codec.unit(this));
        try {
            getType.setAccessible(true);
            Object type = getType.invoke(this);
            if (type == null) return (MapCodec) MapCodec.assumeMapUnsafe(Codec.unit(this));
            if (type instanceof MapCodec<?> mapCodec) return (MapCodec) mapCodec;
            Object codec = RegistryValues.toGame(BuiltInRegistries.REGISTRY.getValue(Registries.STRUCTURE_PROCESSOR.registry()), type);
            if (codec instanceof MapCodec<?> mapCodec) return (MapCodec) mapCodec;
            if (codec instanceof Codec<?> value) return (MapCodec) MapCodec.assumeMapUnsafe(value);
            throw new IllegalStateException("Legacy structure processor type returned " + codec.getClass().getName());
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Cannot get the codec for legacy structure processor " + getClass().getName(), e);
        }
    }

    private static Method findLegacyTypeGetter(Class<?> type) {
        for (Class<?> current = type; current != null && current != W26StructureProcessor.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals("getType") && method.getParameterCount() == 0) return method;
            }
        }
        return null;
    }
}
