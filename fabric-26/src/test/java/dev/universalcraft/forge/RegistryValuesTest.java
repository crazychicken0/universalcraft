package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistryValuesTest {
    @Test
    void legacyStructureTypeIsWrappedForTargetRegistryAndReturnedToMod() {
        MapCodec<?> codec = Codec.INT.fieldOf("value");
        LegacyStructureType legacy = new LegacyStructureType(codec);
        Registry<?> registry = registry(Registries.STRUCTURE_TYPE);

        Object target = RegistryValues.toGame(registry, legacy);

        assertTrue(target instanceof StructureType<?>);
        assertSame(codec, ((StructureType<?>) target).codec());
        assertSame(legacy, RegistryValues.toMod(registry, target));
    }

    @Test
    void mapCodecStructureTypeIsWrappedInsteadOfStoredAsRegistryValue() {
        MapCodec<?> codec = Codec.INT.fieldOf("value");
        Registry<?> registry = registry(Registries.STRUCTURE_TYPE);

        Object target = RegistryValues.toGame(registry, codec);

        assertTrue(target instanceof StructureType<?>);
        assertSame(codec, ((StructureType<?>) target).codec());
        assertSame(codec, RegistryValues.toMod(registry, target));
    }

    @Test
    void targetStructureTypeStaysATypeInsteadOfBecomingItsMapCodec() {
        MapCodec<?> codec = Codec.INT.fieldOf("value");
        StructureType<?> targetType = () -> (MapCodec) codec;

        Object target = RegistryValues.toGame(registry(Registries.STRUCTURE_TYPE), targetType);

        assertSame(targetType, target);
    }

    private static Registry<?> registry(Object key) {
        return (Registry<?>) Proxy.newProxyInstance(Registry.class.getClassLoader(), new Class<?>[]{Registry.class},
                (proxy, method, args) -> method.getName().equals("key") ? key : null);
    }

    public static final class LegacyStructureType {
        private final MapCodec<?> codec;

        LegacyStructureType(MapCodec<?> codec) {
            this.codec = codec;
        }

        public Codec<?> codec() {
            return codec.codec();
        }
    }
}
