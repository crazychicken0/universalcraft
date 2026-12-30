package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.component.CustomData;

import java.lang.reflect.Field;

/** Codec field used by pre-26.4 CustomData callers. */
public final class C26CustomData {
    private C26CustomData() { }

    @SuppressWarnings("unchecked")
    public static Codec<CustomData> codec() {
        for (String name : new String[] {"CODEC", "CODEC_WITH_ID"}) {
            try {
                Field field = CustomData.class.getDeclaredField(name);
                field.setAccessible(true);
                return (Codec<CustomData>) field.get(null);
            } catch (NoSuchFieldException ignored) {
                // The field name changed with the data component format.
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not read CustomData codec " + name, e);
            }
        }
        throw new IllegalStateException("26.4 CustomData has no codec field");
    }
}
